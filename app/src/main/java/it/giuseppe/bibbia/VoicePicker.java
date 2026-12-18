package it.giuseppe.bibbia;

import android.graphics.Typeface;
import android.media.AudioManager;
import android.view.Gravity;
import android.widget.*;
import static it.giuseppe.bibbia.Surface.*;
import static it.giuseppe.bibbia.Speech.*;

final class VoicePicker {
    // Keep the original preference and cache IDs, including zero-based 4 and 9.
    private static final int[] DISPLAY={10,11,4,9};
    static boolean supported(int id){
        for(int voice:DISPLAY)if(id==voice)return true;
        return false;
    }
    private static final String[] TIMBRE={"Maschile · Profonda","Femminile · Dolce","Femminile","Maschile"};
    private static final String[] STYLES={"Naturale","Calma","Meditativa"};
    private static final String[] DETAILS={"Tono naturale, senza pause aggiunte.",
            "Tono morbido e pause brevi tra i versetti.",
            "Tono più basso e pause lunghe tra i versetti."};
    final Speech speech;
    final MainActivity a;
    final Surface.Panel panel;
    boolean restart;
    private LinearLayout styles, options;
    private TextView details,save;
    private int chosen,style,rate;
    private boolean preview;

    VoicePicker(Speech speech,boolean restart){
        this.speech=speech;this.restart=restart;
        a=speech.ui;style=speech.style;rate=speech.rate;
        panel=a.new Panel("Voci e ritmo");
        chosen=speech.neural;
    }

    void open(){
        LinearLayout l=panel.content();a.pad(l,18,14);
        a.put(l,a.caps("Stile di lettura"));a.space(l,12);
        styles=a.box(false);a.put(l,styles);
        details=a.center("",14,a.muted,Typeface.DEFAULT);
        a.pad(details,0,13);a.put(l,details);
        a.space(l,6);a.rule(l);a.space(l,20);
        TextView sample=a.center("«"+sampleText().replace(": ",":\n")+"»",21,a.ink,SERIF);
        sample.setLineSpacing(a.dp(2),1.08f);a.put(l,sample);a.space(l,8);
        a.put(l,a.center("Ascolta un’anteprima del Salmo 23.",14,a.muted,Typeface.DEFAULT));
        a.space(l,12);
        options=a.box(true);a.put(l,options);
        a.rule(panel.root);
        LinearLayout bottom=a.box(true);a.pad(bottom,18,12);
        save=a.chip("",true,this::save);a.put(bottom,save);a.put(panel.root,bottom);
        panel.setOnDismissListener(d->{
            speech.picker=null;
            if(speech.disposed)return;
            speech.stopAudio();
            if(speech.current>=0){
                if(restart)speech.resume();
                else speech.updateControls();
            }
        });
        draw();panel.show();
    }

    void draw(){
        styles.removeAllViews();
        for(int i=0;i<STYLES.length;i++){
            int k=i;
            if(k!=0)a.space(styles,5);
            TextView t=a.chip(STYLES[k],style==k,()->{
                boolean replay=preview;
                stop();style=k;rate=DEFAULT_RATE[k];draw();
                if(replay)listen(chosen);
            });
            t.setTextSize(14);t.setSelected(k==style);
            a.add(styles,t,0,WRAP,k==2?1.21f:1f);
        }
        String tempo=Float.toString(speech.speeds[rate]).replace(".0","").replace('.',',');
        details.setText(tempo+"×  ·  "+DETAILS[style]);
        options.removeAllViews();
        for(int i=0;i<DISPLAY.length;i++){
            int k=DISPLAY[i];
            if(i==0||i==2){
                if(i==2)a.space(options,6);
                a.put(options,a.caps(i==0?"Voci consigliate":"Altre voci incluse"));
                a.space(options,8);
            }
            boolean selected=chosen==k;
            boolean listening=selected&&preview;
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
            TextView description=a.txt(TIMBRE[i],14,a.muted,Typeface.DEFAULT);
            a.pad(description,6,0);a.put(text,description);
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
        return k<ItalianVoice.FIRST?"Voce "+(k+1):ItalianVoice.NAMES[k-ItalianVoice.FIRST];
    }

    void stop(){
        if(!preview)return;
        preview=false;speech.stopAudio();draw();
    }
    private String sampleText(){
        String text=a.at(a.bible.byReference.get("Salmi 23,1")).text;
        return text.split("\\. ",3)[2];
    }
    private void listen(int k){
        stop();
        if(speech.app.getSystemService(AudioManager.class).requestAudioFocus(speech.audio)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){
            a.toast("Audio non disponibile. Riprova tra poco.");return;
        }
        chosen=k;
        preview=true;
        speech.narration.sample(k,rate,style,this::stop);
        draw();
    }
    private void save(){
        stop();
        if(speech.neural!=chosen){
            speech.offset=0;
            speech.narration.reset();
        }
        speech.neural=chosen;
        speech.style=style;speech.rate=rate;
        a.prefs.edit().putInt("neural",speech.neural).putInt("style",style).putInt("rate",rate).apply();
        panel.dismiss();
    }
}
