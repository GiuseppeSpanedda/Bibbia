package it.giuseppe.bibbia;

import android.app.ActivityManager;
import android.content.Context;
import android.net.Uri;
import android.os.Process;
import android.os.SystemClock;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Locale;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;

/** One inference or transfer at a time, independent of the reading and audio threads. */
final class LocalAI {
    static final ExecutorService queue=Executors.newSingleThreadExecutor();
    private static final AtomicLong ids=new AtomicLong();
    private static final boolean engine;
    static {
        boolean loaded=false;
        if(Process.is64Bit()){
            try {System.loadLibrary("study");loaded=true;}catch(LinkageError ignored){}
        }
        engine=loaded;
    }
    static final class Device {
        final File dir;
        final int total,spare,cores;
        final long free;
        final StudyModel recommended;
        Device(Context c,boolean benchmark){
            dir=c.getNoBackupFilesDir();
            ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();
            c.getSystemService(ActivityManager.class).getMemoryInfo(info);
            total=(int)(info.totalMem>>20);
            spare=info.lowMemory?0:(int)(Math.max(0,info.availMem-info.threshold)>>20);
            cores=Runtime.getRuntime().availableProcessors();
            free=dir.getUsableSpace();
            int tier=benchmark?speed():3;
            if(benchmark){
                for(StudyModel model:StudyModel.values()){
                    if(slow(c,model))tier=Math.min(tier,Math.max(0,model.ordinal()-1));
                }
            }
            recommended=engine?StudyModel.best(dir,total,spare,free,cores,tier):null;
        }
        boolean supports(StudyModel model){
            return engine&&total>=model.ram&&spare>=model.available&&model.fits(dir,free);
        }
        String info(){
            if(!engine)return "Chat locale non disponibile su questa architettura. Puoi usare la guida offline.";
            return String.format(Locale.ITALY,"%.1f GB di RAM · %.1f GB liberi su disco",total/1024.,free/1e9);
        }
        private static volatile int sink;
        // A short CPU and memory probe. Caps the recommendation on slower devices.
        private static int speed(){
            int[] block=new int[1024*1024];
            for(int i=0;i<block.length;i++)block[i]=i*31;
            long begin=System.nanoTime();
            int sum=0;
            for(int n=0;n<16;n++)for(int x:block)sum+=(x&15)*(x>>>4);
            sink=sum;
            long ms=(System.nanoTime()-begin)/1000000;
            return ms<24?3:ms<48?2:ms<110?1:0;
        }
    }

    private final long id=ids.incrementAndGet();
    volatile boolean stopped;
    private volatile boolean running;
    private long firstToken;
    static boolean slow(Context c,StudyModel model){
        return c.getSharedPreferences("ai-speed",0).getBoolean(model.name,false);
    }
    private final ByteArrayOutputStream text=new ByteArrayOutputStream();
    private Consumer<String> output;
    private native int generate(long id,String model,byte[] prompt,int threads,int limit);
    private static native void cancel(long id);
    void stop(){
        stopped=true;
        if(running)cancel(id);
    }
    // Called via JNI on the serial executor. Only timing, never text, is persisted.
    private void progress(int percent){
        if(!stopped)output.accept(percent==0?"Lettura del contesto…":"Lettura del contesto · "+percent+"%");
    }
    private void emit(byte[] bytes){
        if(firstToken==0)firstToken=SystemClock.elapsedRealtime();
        text.write(bytes,0,bytes.length);
        if(stopped||output==null)return;
        String s=new String(text.toByteArray(),StandardCharsets.UTF_8);
        if(!s.endsWith("\uFFFD"))output.accept(s.trim());
    }
    String answer(Context context,StudyModel model,String prompt,Consumer<String> update)throws IOException{
        Device device=new Device(context,false);
        if(!device.supports(model)||!model.installed(device.dir))
            throw new IOException("Memoria insufficiente o modello assente. Chiudi altre app o scegli un modello più leggero.");
        output=update;
        long start=SystemClock.elapsedRealtime();
        running=true;
        int n;
        try{
            if(stopped)throw new CancellationException();
            n=generate(id,model.file(device.dir).getAbsolutePath(),prompt.getBytes(StandardCharsets.UTF_8),
                    Math.max(1,Math.min(4,device.cores-1)),176);
        }finally{running=false;output=null;}
        if(stopped)throw new CancellationException();
        if(n==-2)throw new IOException("Testo troppo lungo. Prova con una domanda più breve.");
        String result=new String(text.toByteArray(),StandardCharsets.UTF_8).trim();
        if(n<1||result.isEmpty())throw new IOException("Risposta non disponibile. Riprova con un modello più leggero.");
        long duration=SystemClock.elapsedRealtime()-firstToken;
        boolean slow=firstToken-start>25000||(n>=24&&duration>n*400L);
        context.getSharedPreferences("ai-speed",0).edit().putBoolean(model.name,slow).apply();
        if(n==176)result+="…";
        return result;
    }

    private static HttpsURLConnection connect(StudyModel model,long offset)throws IOException{
        URL url=new URL(model.url);
        for(int i=0;i<5;i++){
            HttpsURLConnection con=(HttpsURLConnection)url.openConnection();
            con.setInstanceFollowRedirects(false);
            con.setConnectTimeout(15000);con.setReadTimeout(20000);
            con.setRequestProperty("Accept-Encoding","identity");
            if(offset>0)con.setRequestProperty("Range","bytes="+offset+"-");
            int status=con.getResponseCode();
            if(status==200||status==206)return con;
            String next=con.getHeaderField("Location");
            con.disconnect();
            if(status<300||status>=400||next==null)break;
            url=new URL(url,next);
            if(!"https".equals(url.getProtocol()))break;
        }
        throw new IOException("Download non disponibile. Puoi anche usare il file dal PC.");
    }
    void install(Context c,StudyModel model,Uri uri,Consumer<String> progress)throws Exception{
        Device device=new Device(c,false);
        File dir=device.dir,part=model.part(dir);
        if(!device.supports(model))throw new IOException("Spazio o memoria insufficienti per questo modello.");
        if(model.installed(dir))return;
        if(uri!=null&&device.free<model.bytes+350000000L-part.length())throw new IOException("Spazio insufficiente.");
        long pos=uri==null?part.length():0;
        HttpsURLConnection connection=null;
        byte[] buffer=new byte[256*1024];
        try{
            if(pos<model.bytes){
                InputStream source;
                if(uri==null){
                    connection=connect(model,pos);
                    if(connection.getResponseCode()==200)pos=0;
                    else if(!String.valueOf(connection.getHeaderField("Content-Range")).startsWith("bytes "+pos+"-"))
                        throw new IOException("Ripresa del download non riuscita.");
                    source=connection.getInputStream();
                }else source=c.getContentResolver().openInputStream(uri);
                if(source==null)throw new IOException("File non leggibile.");
                try(InputStream in=source;FileOutputStream out=new FileOutputStream(part,pos>0)){
                    long last=0;
                    for(int n;(n=in.read(buffer))!=-1;){
                        if(stopped)throw new CancellationException();
                        pos+=n;
                        if(pos>model.bytes)throw new IOException("Dimensione errata. Seleziona "+model.filename);
                        out.write(buffer,0,n);
                        if(SystemClock.elapsedRealtime()-last>250){
                            progress.accept(String.format(Locale.ITALY,"%d%% · %d MB di %d MB",pos*100/model.bytes,pos/1000000,model.bytes/1000000));
                            last=SystemClock.elapsedRealtime();
                        }
                    }
                }
            }
            if(pos!=model.bytes)throw new IOException(uri==null?"Download interrotto. Riprova per riprendere.":"Scegli "+model.filename);
            progress.accept("Verifica del modello…");
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            try(InputStream in=new FileInputStream(part)){
                for(int n;(n=in.read(buffer))!=-1;){
                    if(stopped)throw new CancellationException();
                    digest.update(buffer,0,n);
                }
            }
            StringBuilder hash=new StringBuilder();
            for(byte b:digest.digest())hash.append(String.format(Locale.ROOT,"%02x",b&255));
            if(!hash.toString().equals(model.hash)){
                part.delete();
                throw new IOException("Verifica fallita. Serve il file originale "+model.filename);
            }
            if(stopped)throw new CancellationException();
            if(!part.renameTo(model.file(dir)))throw new IOException("Impossibile salvare il modello.");
            for(StudyModel other:StudyModel.values())if(other!=model){
                other.file(dir).delete();other.part(dir).delete();
            }
        }finally{
            if(connection!=null)connection.disconnect();
            if(uri!=null||part.length()>model.bytes)part.delete();
        }
    }
}
