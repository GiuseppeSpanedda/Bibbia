package it.giuseppe.bibbia;

import android.graphics.Typeface;
import android.media.AudioManager;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.view.Gravity;
import android.widget.*;
import java.util.ArrayList;
import static it.giuseppe.bibbia.Surface.*;
import static it.giuseppe.bibbia.Speech.*;

final class VoicePicker {
    // IDs 0–9 belong to the original voices and are persisted in existing installations.
    private static final int[] DISPLAY={10,11,12,13,0,1,2,3,4,5,6,7,8,9};
    private static final String[] TIMBRE={"Maschile · Profonda","Femminile · Dolce","Maschile · Calda","Femminile · Delicata"};
    private static final String[] STYLES={"Naturale","Calma","Meditativa"};
    private static final String[] DETAILS={"Tono naturale, senza pause aggiunte.",
            "Tono morbido e pause brevi tra i versetti.",
            "Tono più basso e pause lunghe tra i versetti."};
    final Speech speech;
    final MainActivity a;
    final Surface.Panel panel;
    ArrayList<Voice> voices=new ArrayList<>();
    boolean builtin;
    boolean restart;
    private LinearLayout styles, options, banks;
    private TextView details,save;
    private int chosen,style,rate;
    private String preview;

    VoicePicker(Speech speech,boolean restart){
        this.speech=speech;this.restart=restart;
        a=speech.ui;style=speech.style;rate=speech.rate;
        panel=a.new Panel("Voci e ritmo");
        builtin=speech.neural>=0;
        chosen=Math.max(0,speech.neural);
    }

    void bank(boolean local){
        if(speech.loading)return;
        stop();builtin=local;
        if(builtin){chosen=speech.neural>=0?speech.neural:ItalianVoice.FIRST;draw();return;}
        voices.clear();chosen=0;
        speech.initialize(()->{
            if(speech.picker!=this)return;
            voices=speech.localVoices();
            String name=a.prefs.getString("voice","");
            for(int i=0;i<voices.size();i++)if(voices.get(i).getName().equals(name))chosen=i;
            draw();
        });
        draw();
    }
    void noAndroid(){
        voices.clear();draw();
    }

    void open(){
        LinearLayout l=panel.content();a.pad(l,18,18);
        a.put(l,a.caps("Stile di lettura"));a.space(l,12);
        styles=a.box(false);a.put(l,styles);
        details=a.center("",14,a.muted,Typeface.DEFAULT);
        a.pad(details,0,13);a.put(l,details);
        a.space(l,6);a.rule(l);a.space(l,20);
        banks=a.box(false);a.put(l,banks);a.space(l,12);
        TextView sample=a.center("«"+sampleText().replace(": ",":\n")+"»",21,a.ink,SERIF);
        sample.setLineSpacing(a.dp(2),1.08f);a.put(l,sample);a.space(l,8);
        a.put(l,a.center("Premi ▶ per confrontare le voci sintetiche sul Salmo 23.",14,a.muted,Typeface.DEFAULT));
        a.space(l,12);
        options=a.box(true);a.put(l,options);
        a.put(l,a.option(R.drawable.ic_voice,"Gestisci le voci Android",()->{
            restart=false;
            panel.dismiss();
            speech.help(false);
        }));
        a.rule(panel.root);
        LinearLayout bottom=a.box(true);a.pad(bottom,18,12);
        save=a.chip("",true,this::save);a.put(bottom,save);a.put(panel.root,bottom);
        panel.setOnDismissListener(d->{
            speech.picker=null;
            if(speech.disposed)return;
            speech.stopAudio();
            if(speech.loading){
                speech.loading=false;speech.tts.shutdown();speech.tts=null;
            }
            if(speech.neural<0&&speech.ready&&!speech.chooseVoice()){speech.unavailable();return;}
            if(speech.current>=0){
                if(restart)speech.resume();
                else speech.updateControls();
            }
        });
        draw();panel.show();if(!builtin)bank(false);
    }

    void draw(){
        styles.removeAllViews();
        for(int i=0;i<STYLES.length;i++){
            int k=i;
            if(k!=0)a.space(styles,5);
            TextView t=a.chip(STYLES[k],style==k,()->{
                boolean replay=preview!=null;
                stop();style=k;rate=DEFAULT_RATE[k];draw();
                if(replay)listen(chosen);
            });
            t.setTextSize(14);t.setSelected(k==style);
            a.add(styles,t,0,WRAP,k==2?1.21f:1f);
        }
        String tempo=Float.toString(speech.speeds[rate]).replace(".0","").replace('.',',');
        details.setText(tempo+"×  ·  "+DETAILS[style]);
        banks.removeAllViews();
        a.add(banks,a.chip("Narratori · "+DISPLAY.length,builtin,()->bank(true)),0,WRAP,1);
        a.space(banks,7);a.add(banks,a.chip("Android",!builtin,()->bank(false)),0,WRAP,1);
        options.removeAllViews();
        save.setEnabled(builtin||!voices.isEmpty());
        if(!builtin&&voices.isEmpty()){
            String info=speech.loading?"Cerco le voci italiane…":"Nessuna voce Android italiana offline. Puoi usare i narratori inclusi.";
            a.put(options,a.center(info,16,a.muted,Typeface.DEFAULT));
            save.setText("Seleziona una voce");return;
        }
        for(int i=0;i<(builtin?DISPLAY.length:voices.size());i++){
            int k=builtin?DISPLAY[i]:i;
            if(builtin&&(i==0||i==2||i==4)){
                a.space(options,i==0?4:11);
                a.put(options,a.caps(i==0?"Voci consigliate":i==2?"Altre voci italiane":"Voci classiche"));
                a.space(options,8);
            }
            boolean selected=chosen==k;
            boolean listening=selected&&preview!=null;
            LinearLayout row=a.box(false);a.pad(row,10,7);
            row.setBackground(a.shape(selected?a.soft:a.bg,16));
            String label=label(k);
            LinearLayout text=a.box(true);text.setGravity(Gravity.CENTER_VERTICAL);
            TextView name=a.txt(label,18,selected?a.green:a.ink,BOLD);
            name.setCompoundDrawables(selected?a.icon(R.drawable.ic_check,a.green,22):null,null,null,null);
            name.setCompoundDrawablePadding(a.dp(10));
            a.pad(name,6,0);
            name.setSelected(selected);name.setGravity(Gravity.CENTER_VERTICAL);
            a.put(text,name);
            if(builtin){
                String sub=k>=ItalianVoice.FIRST?TIMBRE[k-ItalianVoice.FIRST]:k<5?"Femminile":"Maschile";
                TextView description=a.txt(sub,14,a.muted,Typeface.DEFAULT);
                a.pad(description,6,0);a.put(text,description);
            }
            text.setMinimumHeight(a.dp(48));text.setSelected(selected);
            a.action(text,()->{stop();chosen=k;draw();});
            a.add(row,text,0,WRAP,1);
            ImageView play=a.button(listening?R.drawable.ic_pause:R.drawable.ic_play,
                    (listening?"Ferma anteprima ":"Prova ")+label,selected?a.bg:a.green,
                    ()->{if(listening)stop();else listen(k);});
            play.setBackground(a.shape(selected?a.green:a.soft,26));
            a.add(row,play,48,48,0);
            a.put(options,row);a.space(options,6);
        }
        save.setText("Usa "+label(chosen)+" · "+STYLES[style]);
    }

    private String label(int k){
        if(!builtin)return "Android "+(k+1);
        return k<ItalianVoice.FIRST?"Voce "+(k+1):ItalianVoice.NAMES[k-ItalianVoice.FIRST];
    }

    void stop(){
        if(preview==null)return;
        preview=null;speech.stopAudio();draw();
    }
    void finished(String id,boolean error){
        if(preview==null||id==null||!id.startsWith(preview+"/"))return;
        if(error||id.endsWith("/end"))stop();
        if(error)a.toast("Anteprima non disponibile. Prova un’altra voce.");
    }
    private String sampleText(){
        String text=a.at(a.bible.byReference.get("Salmi 23,1")).text;
        return text.split("\\. ",3)[2];
    }
    private void listen(int k){
        stop();
        if(!builtin&&!speech.apply(voices.get(k))){a.toast("Voce non disponibile sul dispositivo.");return;}
        if(speech.app.getSystemService(AudioManager.class).requestAudioFocus(speech.audio)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){
            a.toast("Audio non disponibile. Riprova tra poco.");return;
        }
        chosen=k;
        preview="example-"+(++speech.token);
        if(builtin){
            speech.narration.sample(k,rate,style,this::stop);draw();return;
        }
        TextToSpeech t=speech.tts;
        t.setSpeechRate(speech.speeds[rate]);t.setPitch(PITCH[style]);
        int psalm=a.bible.byReference.get("Salmi 23,1");
        String first=sampleText();
        if(t.speak(first,TextToSpeech.QUEUE_FLUSH,null,preview+"/begin")==TextToSpeech.ERROR||
                (GAP[style]>0&&t.playSilentUtterance(GAP[style],TextToSpeech.QUEUE_ADD,preview+"/gap")==TextToSpeech.ERROR)||
                t.speak(a.at(psalm+1).text,TextToSpeech.QUEUE_ADD,null,preview+"/end")==TextToSpeech.ERROR){
            finished(preview+"/end",true);return;
        }
        draw();
    }
    private void save(){
        stop();
        if(!builtin){
            Voice selected=voices.get(chosen);
            if(!speech.apply(selected)){a.toast("Scegli una voce disponibile.");return;}
            a.prefs.edit().putString("voice",selected.getName()).apply();
        }
        int nextVoice=builtin?chosen:-1;
        if(speech.neural!=nextVoice){
            speech.offset=0;
            speech.narration.reset();
        }
        speech.neural=nextVoice;
        speech.style=style;speech.rate=rate;
        a.prefs.edit().putInt("neural",speech.neural).putInt("style",style).putInt("rate",rate).apply();
        panel.dismiss();
    }
}
