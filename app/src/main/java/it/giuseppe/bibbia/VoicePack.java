package it.giuseppe.bibbia;

import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.security.*;
import java.util.*;
import java.util.function.*;

/** Trusted offsets and digests come from the APK. User-selected data is never unpacked. */
enum VoicePack {
    CLASSIC("Classiche","Voci 1–10"), POCKET("Giovanni-Anna","Giovanni e Anna");

    final String name,label;
    private final Properties entries=new Properties();
    private long size;
    private File file;

    VoicePack(String name,String label){this.name=name;this.label=label;}
    static VoicePack forVoice(int id){
        if(id<0)return null;
        if(id<ItalianVoice.FIRST)return CLASSIC;
        return id>=ItalianVoice.POCKET?POCKET:null;
    }
    static boolean available(int id){
        VoicePack pack=forVoice(id);
        return pack==null||pack.installed();
    }
    void init(Context app){
        try(InputStream in=app.getAssets().open(name+".properties")){
            entries.load(in);
            size=Long.parseLong(entries.getProperty("bytes"));
            file=new File(app.getNoBackupFilesDir(),name+".bin");
            // Discard incomplete copies after a process interruption.
            partial().delete();
        }catch(IOException e){throw new IllegalStateException("Indice voci mancante",e);}
    }
    private File partial(){return new File(file.getParentFile(),name+".part");}
    boolean installed(){return file.length()==size;}
    String space(){return Math.round(size/1e6)+" MB";}
    String filename(){return file.getName();}
    boolean remove(){return file.delete();}

    ByteBuffer open(String asset)throws IOException{
        String value=entries.getProperty(asset);
        if(value==null)throw new IOException("Componente vocale non trovato");
        String[] parts=value.split(",");
        try(FileInputStream in=new FileInputStream(file)){
            return in.getChannel().map(FileChannel.MapMode.READ_ONLY,Long.parseLong(parts[0]),Long.parseLong(parts[1]))
                    .order(ByteOrder.LITTLE_ENDIAN);
        }
    }

    synchronized void install(Context context,Uri uri,BooleanSupplier cancelled,IntConsumer progress)throws Exception{
        if(installed())return;
        if(file.getParentFile().getUsableSpace()<size+8_000_000L)throw new IOException("Spazio insufficiente per "+space()+".");
        MessageDigest sha=MessageDigest.getInstance("SHA-256");
        File temp=partial();
        try{
            try(InputStream in=context.getContentResolver().openInputStream(uri);
                FileOutputStream out=new FileOutputStream(temp)){
                if(in==null)throw new IOException("File non leggibile.");
                byte[] block=new byte[128*1024];
                long total=0;
                int percent=-1;
                for(int n;(n=in.read(block))!=-1;){
                    if(cancelled.getAsBoolean())return;
                    total+=n;
                    if(total>size)throw wrongFile();
                    sha.update(block,0,n);out.write(block,0,n);
                    int next=(int)(total*100/size);
                    if(next!=percent){percent=next;progress.accept(percent);}
                }
                if(total!=size)throw wrongFile();
            }
            StringBuilder digest=new StringBuilder();
            for(byte b:sha.digest())digest.append(String.format(Locale.ROOT,"%02x",b&255));
            if(!entries.getProperty("sha256").equals(digest.toString()))throw wrongFile();
            if(!cancelled.getAsBoolean()&&!temp.renameTo(file))throw new IOException("Impossibile salvare il pacchetto.");
        }finally{temp.delete();}
    }
    private IOException wrongFile(){return new IOException("File errato o incompleto. Scegli "+filename()+".");}
}
