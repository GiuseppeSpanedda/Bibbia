package it.giuseppe.bibbia;

import android.content.*;
import android.media.*;
import android.os.*;
import android.widget.Toast;

final class Speech {
    final BibleApp app;
    final Bible bible;
    final SharedPreferences prefs;
    final Handler handler=new Handler(Looper.getMainLooper());
    MainActivity ui;
    boolean preparing;
    AudioFocusRequest audio;
    boolean playing,disposed;
    int current=-1,offset,rate,style;
    VoicePicker picker;
    final Narration narration;
    int neural;
    static final int[] DEFAULT_RATE={2,1,0};
    static final int[] GAP={0,450,900};
    static final float[] PITCH={1f,.96f,.92f};
    final float[] speeds={.75f,.9f,1f,1.15f,1.3f,1.5f};
    Speech(BibleApp app,Bible bible){
        this.app=app;this.bible=bible;
        prefs=app.getSharedPreferences("studio",Context.MODE_PRIVATE);
        style=prefs.getInt("style",prefs.contains("rate")?0:1);
        rate=prefs.getInt("rate",DEFAULT_RATE[style]);
        int saved=prefs.getInt("neural",-1);
        neural=VoicePicker.supported(saved)?saved:ItalianVoice.FIRST;
        if(saved!=neural||prefs.contains("voice"))
            prefs.edit().remove("voice").putInt("neural",neural).apply();
        narration=new Narration(this);
        audio=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setOnAudioFocusChangeListener(change->{if(change<0)pause();}).build();
    }
    Bible.Verse at(int i){return bible.verses.get(i);}
    int count(){return bible.verses.size();}
    void attach(MainActivity screen){
        ui=screen;
        if(current>=0){ui.player();ui.follow(current);}
        else {ui.navigation();ui.refresh();}
        ui.buffering(preparing);
    }
    void detach(MainActivity screen){
        if(ui!=screen)return;
        if(picker!=null){picker.restart=false;picker.stop();}
        ui=null;
    }
    void toast(String msg){Toast.makeText(app,msg,Toast.LENGTH_SHORT).show();}
    void savePosition(){
        if(current>=0&&current<count())prefs.edit().putString("last",at(current).ref()).putInt("offset",0).apply();
    }
    void follow(int i){
        savePosition();
        if(ui!=null)ui.follow(i);
        if(app.service!=null)app.service.publish(this);
    }
    void followWord(int i,int pos){if(ui!=null)ui.followWord(i,pos);}
    void buffering(boolean active){preparing=active;if(ui!=null)ui.buffering(active);}
    void updateControls(){
        if(ui!=null)ui.player();
        if(app.service!=null)app.service.publish(this);
    }
    private boolean launch(){
        if(app.service!=null)return true;
        try{app.startForegroundService(new Intent(app,PlaybackService.class));return true;}
        catch(IllegalStateException|SecurityException e){toast("Apri la Bibbia per avviare l’ascolto.");return false;}
    }
    void start(int i){
        if(playing)stopAudio();
        narration.reset();
        current=i;offset=0;
        resume();
    }
    void settings(){
        if(picker!=null||ui==null)return;
        boolean restart=playing;
        pause();
        picker=new VoicePicker(this,restart);
        picker.open();
    }
    void resume(){
        if(current<0||disposed||playing||picker!=null||!launch())return;
        playing=true;
        if(app.getSystemService(AudioManager.class).requestAudioFocus(audio)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){
            playing=false;toast("Audio non disponibile. Riprova tra poco.");updateControls();return;
        }
        if(ui!=null)ui.player();
        say();
    }
    void say(){
        while(current<count()&&at(current).text.equals("—"))current++;
        if(current>=count()){end();return;}
        follow(current);
        narration.say();
    }
    void move(int delta){
        int next=current+delta;
        while(next>=0&&next<count()&&at(next).text.equals("—"))next+=delta;
        if(next<0||next>=count())return;
        current=next;offset=0;narration.reset();
        if(playing)say();else follow(current);
    }
    String speedLabel(){return Float.toString(speeds[rate]).replace(".0","").replace('.',',')+"×";}
    void speed(){
        if(playing)narration.remember();
        rate=(rate+1)%speeds.length;prefs.edit().putInt("rate",rate).apply();
        updateControls();if(playing)say();
    }
    void toggle(){if(playing)pause();else resume();}
    void pause(){
        if(picker!=null){picker.restart=false;picker.stop();return;}
        if(!playing)return;
        narration.remember();
        stopAudio();updateControls();
    }
    void stopAudio(){
        playing=false;
        narration.stop();
        app.getSystemService(AudioManager.class).abandonAudioFocusRequest(audio);
    }
    void end(){
        stopAudio();narration.reset();narration.unload();current=-1;
        if(app.service!=null)app.service.finish();
        if(ui!=null){ui.navigation();ui.refresh();}
    }
    void release(){
        disposed=true;if(picker!=null)picker.panel.dismiss();
        stopAudio();narration.release();
    }
}
