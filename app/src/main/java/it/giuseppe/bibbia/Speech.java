package it.giuseppe.bibbia;

import android.content.*;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.speech.tts.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Speech {
    final BibleApp app;
    final Bible bible;
    final SharedPreferences prefs;
    final Handler handler=new Handler(Looper.getMainLooper());
    MainActivity ui;
    boolean preparing;
    TextToSpeech tts;
    AudioFocusRequest audio;
    boolean playing,ready,loading,disposed;
    int current=-1,offset,base,token,rate,style;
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
        // Keep the 1.3 default on upgrades, including readers who never opened the picker.
        int initial=prefs.contains("voice")?-1:(prefs.getAll().isEmpty()?ItalianVoice.FIRST:4);
        neural=prefs.getInt("neural",initial);
        if(!prefs.contains("neural"))prefs.edit().putInt("neural",neural).apply();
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
        if(loading)return;
        if(playing)stopAudio();
        narration.reset();
        current=i;offset=0;
        resume();
    }
    void settings(){
        if(loading||picker!=null||ui==null)return;
        boolean restart=playing;
        pause();
        picker=new VoicePicker(this,restart);
        picker.open();
    }
    void initialize(Runnable next){
        if(!ready){
            loading=true;
            int init=++token;
            tts=new TextToSpeech(app,status->handler.post(()->{
                if(disposed||!loading||token!=init)return;
                loading=false;
                if(status!=TextToSpeech.SUCCESS||!chooseVoice()){unavailable();return;}
                ready=true;
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                    public void onStart(String id){}
                    public void onRangeStart(String id,int start,int end,int frame){
                        handler.post(()->{
                            if(valid(id)){offset=base+start;followWord(current,offset);}
                        });
                    }
                    public void onDone(String id){
                        handler.post(()->{
                            if(picker!=null){picker.finished(id,false);return;}
                            if(!valid(id))return;
                            if(current+1>=count()){end();return;}
                            current++;offset=0;
                            follow(current);
                            handler.postDelayed(()->{if(valid(id))say();},GAP[style]);
                        });
                    }
                    public void onError(String id){
                        handler.post(()->{
                            if(picker!=null)picker.finished(id,true);
                            else if(valid(id))unavailable();
                        });
                    }
                });
                next.run();
            }));
        }else next.run();
    }
    boolean valid(String id){return !disposed&&playing&&Integer.toString(token).equals(id);}
    ArrayList<Voice> localVoices(){
        ArrayList<Voice> local=new ArrayList<>();
        Set<Voice> voices=tts.getVoices();
        if(voices==null)return local;
        for(Voice v:voices){
            if(!"it".equals(v.getLocale().getLanguage())||v.isNetworkConnectionRequired())continue;
            if(v.getFeatures()!=null&&v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))continue;
            local.add(v);
        }
        // Google also lists the language default as an alias of one of the local voices.
        if(local.stream().anyMatch(v->v.getName().endsWith("-local"))){
            local.removeIf(v->v.getName().equalsIgnoreCase("it-IT-language"));
        }
        local.sort(Comparator.comparingInt(Voice::getQuality).reversed().thenComparing(Voice::getName));
        return local;
    }
    boolean apply(Voice voice){
        if(tts.setVoice(voice)!=TextToSpeech.SUCCESS)return false;
        Voice actual=tts.getVoice();
        return actual!=null&&voice.getName().equals(actual.getName())&&!actual.isNetworkConnectionRequired();
    }
    boolean chooseVoice(){
        ArrayList<Voice> local=localVoices();
        String saved=prefs.getString("voice","");
        for(Voice v:local)if(v.getName().equals(saved)&&apply(v))return true;
        for(Voice v:local)if(apply(v)){
            if(!saved.isEmpty())toast("Voce salvata non disponibile. Uso un’altra voce italiana offline.");
            return true;
        }
        return false;
    }
    void resume(){
        if(current<0||disposed||playing||loading||picker!=null||!launch())return;
        if(neural<0&&!ready){initialize(this::resume);updateControls();return;}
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
        if(neural>=0){narration.say();return;}
        String s=Pronunciation.forSpeech(at(current).text);
        tts.setSpeechRate(speeds[rate]);
        tts.setPitch(PITCH[style]);
        base=offset<s.length()?offset:0;
        if(tts.speak(s.substring(base),TextToSpeech.QUEUE_FLUSH,null,Integer.toString(++token))==TextToSpeech.ERROR)unavailable();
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
        if(playing&&neural>=0)narration.remember();
        rate=(rate+1)%speeds.length;prefs.edit().putInt("rate",rate).apply();
        updateControls();if(playing)say();
    }
    void toggle(){if(playing)pause();else resume();}
    void pause(){
        if(picker!=null){picker.restart=false;picker.stop();return;}
        if(loading){end();return;}
        if(!playing)return;
        if(neural>=0)narration.remember();
        stopAudio();updateControls();
    }
    void stopAudio(){
        playing=false;token++;
        narration.stop();
        if(tts!=null)tts.stop();
        app.getSystemService(AudioManager.class).abandonAudioFocusRequest(audio);
    }
    void end(){
        stopAudio();narration.reset();narration.unload();current=-1;
        if(loading){loading=false;if(tts!=null)tts.shutdown();tts=null;}
        if(app.service!=null)app.service.finish();
        if(ui!=null){ui.navigation();ui.refresh();}
    }
    void release(){
        disposed=true;if(picker!=null)picker.panel.dismiss();
        stopAudio();narration.release();if(tts!=null)tts.shutdown();
    }
    void unavailable(){
        if(picker!=null){
            ready=false;
            if(tts!=null)tts.shutdown();tts=null;
            picker.noAndroid();return;
        }
        end();ready=false;
        if(tts!=null)tts.shutdown();tts=null;help(true);
    }
    void help(boolean error){
        MainActivity a=ui;
        if(a==null){toast("Voce italiana non disponibile. Controlla le impostazioni vocali.");return;}
        Surface.Panel p=a.new Panel("Voce italiana");
        LinearLayout l=p.content();a.pad(l,22,18);
        TextView t=a.txt((error?"La lettura non è partita. Verifica che la voce italiana sia installata sul dispositivo.\n\n":"")+
                "1. Con una connessione attiva, apri le impostazioni di sintesi vocale e seleziona il motore preferito.\n\n"+
                "2. Tocca l’ingranaggio del motore, poi «Installa dati vocali». Scarica Italiano (Italia).\n\n"+
                "3. Torna nella Bibbia e premi Ascolta. Per la prova offline puoi attivare la modalità aereo.\n\n"+
                "Puoi cambiare app o spegnere lo schermo. Per mettere in pausa e riprendere usa i controlli multimediali di Android.",
                17,a.ink,null);
        t.setLineSpacing(a.dp(2),1.2f);a.put(l,t);a.space(l,22);
        a.put(l,a.chip("Apri sintesi vocale",true,()->{
            try{a.startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}
            catch(ActivityNotFoundException e){a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
        }));p.show();
    }
}
