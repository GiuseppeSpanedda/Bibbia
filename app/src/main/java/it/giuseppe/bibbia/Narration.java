package it.giuseppe.bibbia;

import android.content.res.AssetFileDescriptor;
import android.media.*;
import android.util.Log;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.*;
import java.util.concurrent.*;

/** Serial inference with one passage of lookahead and a bounded on-device cache. */
final class Narration {
    final Speech s;
    final BibleApp app;
    private final ExecutorService queue=Executors.newSingleThreadExecutor();
    private final File cache;
    private Supertonic model;
    private ItalianVoice italian;
    private MediaPlayer player;
    private boolean clipReady;
    private String pausedFile;
    private int pausedMs;
    private volatile int epoch;

    Narration(Speech s){
        this.s=s;app=s.app;
        cache=new File(app.getCacheDir(),"narration-v3");
    }
    private int boundary(String t,int pos){
        return Pronunciation.boundary(t,pos);
    }
    void say(){
        stop();
        int n=s.current;
        int from=s.offset<s.at(n).text.length()?s.offset:0;
        playPart(n,from,epoch);
    }
    private void playPart(int n,int from,int request){
        if(request!=epoch||!s.playing)return;
        String t=s.at(n).text;
        int to=boundary(t,from);
        int next=to<t.length()?n:n+1;
        while(next<s.count()&&s.at(next).text.equals("—"))next++;
        final int after=next;
        final int start=after==n?to:0;
        s.offset=from;
        s.buffering(true);
        prepare(n,from,request,file->{
            if(request!=epoch||!s.playing)return;
            try{
                MediaPlayer media=create();
                media.setDataSource(file.getAbsolutePath());
                media.setOnPreparedListener(p->{
                    if(request!=epoch)return;
                    s.buffering(false);
                    clipReady=true;
                    if(file.getName().equals(pausedFile)&&pausedMs>0)
                        p.seekTo(Math.max(0,pausedMs-180),MediaPlayer.SEEK_CLOSEST);
                    pausedFile=file.getName();
                    pausedMs=0;
                    s.followWord(n,from);
                    play(p,s.neural,s.rate,s.style);
                    int time=p.getDuration();
                    s.handler.postDelayed(new Runnable(){
                        public void run(){
                            if(request!=epoch||p!=player||!p.isPlaying())return;
                            int pos=from+(to-from)*p.getCurrentPosition()/Math.max(1,time);
                            s.followWord(n,Math.min(to-1,pos));
                            s.handler.postDelayed(this,450);
                        }
                    },450);
                });
                media.setOnErrorListener((p,x,y)->{if(request==epoch)failed();return true;});
                media.setOnCompletionListener(p->{
                    if(request!=epoch)return;
                    pausedMs=0;pausedFile=null;
                    closePlayer();
                    if(after>=s.count()){s.end();return;}
                    s.current=after;s.offset=start;
                    if(after!=n)s.follow(after);
                    s.handler.postDelayed(()->playPart(after,start,request),after==n?0:Speech.GAP[s.style]);
                });
                media.prepareAsync();
                if(after<s.count())prepare(after,start,request,null);
            }catch(Exception e){Log.e("Narration","play",e);failed();}
        });
    }
    private void prepare(int n,int start,int request,java.util.function.Consumer<File> done){
        int voice=s.neural;
        String t=s.at(n).text;
        int end=boundary(t,start);
        String part=Pronunciation.forSpeech(t).substring(start,end).trim();
        File file=new File(cache,voice+"-"+n+"-"+start+"-"+Integer.toHexString(part.hashCode())+".wav");
        queue.execute(()->{
            if(request!=epoch)return;
            try{
                if(!file.exists()){
                    cache.mkdirs();
                    boolean added=voice>=ItalianVoice.FIRST;
                    if(added){
                        if(model!=null){model.close();model=null;}
                        boolean pocket=voice>=ItalianVoice.POCKET;
                        if(italian!=null&&italian.pocket!=pocket){italian.close();italian=null;}
                        if(italian==null)italian=new ItalianVoice(this::openModel,pocket);
                    }else{
                        if(italian!=null){italian.close();italian=null;}
                        if(model==null)model=new Supertonic();
                    }
                    if(request!=epoch)return;
                    File staging=File.createTempFile("clip",".tmp",cache);
                    try {
                        if(added){
                            float[] samples=italian.render(voice,n,start,()->request!=epoch);
                            if(request!=epoch)return;
                            ItalianVoice.wave(staging,samples);
                        }else model.render(part,voice,staging,()->request!=epoch);
                        if(!staging.renameTo(file))throw new IOException("Cache audio");
                    }finally{staging.delete();}
                    File[] clips=cache.listFiles((d,name)->name.endsWith(".wav"));
                    if(clips!=null){
                        Arrays.sort(clips,Comparator.comparingLong(File::lastModified));
                        long total=0;
                        for(int j=clips.length-1;j>=0;j--){
                            total+=clips[j].length();
                            if(clips.length-j>16||total>8_000_000L)clips[j].delete();
                        }
                    }
                }
                file.setLastModified(System.currentTimeMillis());
                if(done!=null&&request==epoch)s.handler.post(()->done.accept(file));
            }catch(CancellationException ignored){}
            catch(Exception|LinkageError|OutOfMemoryError e){
                Log.e("Narration","synthesis",e);
                if(done!=null)s.handler.post(()->{if(request==epoch)failed();});
            }
        });
    }
    private ByteBuffer openModel(String name)throws IOException{
        if(!name.equals("segments.bin")&&!name.equals("im_nicola.bin")&&!name.equals("if_sara.bin")
                &&!name.equals("model_quantized.onnx"))return VoicePack.POCKET.open(name);
        try(AssetFileDescriptor fd=app.getAssets().openFd("italiano/"+name);
            FileInputStream stream=new FileInputStream(fd.getFileDescriptor())){
            return stream.getChannel().map(FileChannel.MapMode.READ_ONLY,fd.getStartOffset(),fd.getLength());
        }
    }
    private void failed(){
        s.pause();
        s.toast("Sintesi non disponibile. Prova le voci Android in Voci e ritmo.");
    }
    private MediaPlayer create(){
        closePlayer();player=new MediaPlayer();
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
        return player;
    }
    private void play(MediaPlayer p,int voice,int rate,int style){
        try{
            float pace=voice>=ItalianVoice.POCKET?(voice==ItalianVoice.POCKET?.87f:.85f):1f;
            p.setPlaybackParams(new PlaybackParams().setSpeed(s.speeds[rate]*pace/.89f).setPitch(Speech.PITCH[style]));
        }catch(IllegalArgumentException ignored){}
        p.start();
    }
    void sample(int k,int rate,int style,Runnable complete){
        stop();
        int request=epoch;
        String path=k>=ItalianVoice.FIRST?"italiano/"+ItalianVoice.NAMES[k-ItalianVoice.FIRST]+".ogg":
                String.format(Locale.ROOT,"voci/Voce-%02d.ogg",k+1);
        try(AssetFileDescriptor fd=app.getAssets().openFd(path)){
            MediaPlayer media=create();
            media.setDataSource(fd);
            media.setOnCompletionListener(p->{if(request==epoch)complete.run();});
            media.setOnErrorListener((p,x,y)->{if(request==epoch)complete.run();return true;});
            media.setOnPreparedListener(p->{if(request==epoch)play(p,k,rate,style);});
            media.prepareAsync();
        }catch(Exception e){complete.run();s.toast("Anteprima non disponibile");}
    }
    void remember(){
        if(clipReady&&player!=null){
            try{pausedMs=player.getCurrentPosition();}catch(IllegalStateException ignored){}
        }
    }
    void reset(){pausedMs=0;pausedFile=null;}
    void unload(){
        queue.execute(()->{
            if(model!=null){model.close();model=null;}
            if(italian!=null){italian.close();italian=null;}
        });
    }
    private void closePlayer(){clipReady=false;if(player!=null){player.release();player=null;}}
    void stop(){epoch++;closePlayer();s.buffering(false);}
    void release(){
        stop();unload();queue.shutdown();
    }
}
