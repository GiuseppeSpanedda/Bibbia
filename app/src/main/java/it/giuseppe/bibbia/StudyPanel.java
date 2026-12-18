package it.giuseppe.bibbia;

import android.graphics.Typeface;
import android.text.InputFilter;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.concurrent.CancellationException;

import static it.giuseppe.bibbia.Surface.*;

final class StudyPanel {
    private final MainActivity a;
    private final int index;
    private final Bible.Verse verse;
    private final Surface.Panel panel;
    private final LinearLayout body,controls,thread;
    private final ScrollView scroll;
    private LocalAI job;
    private boolean closed;
    private String lastQuestion="",lastReply="";
    private EditText question;
    private String draft="";

    StudyPanel(MainActivity a,int index){
        this.a=a;this.index=index;verse=a.at(index);
        panel=a.new Panel("Approfondisci");
        body=panel.content();a.pad(body,20,16);
        scroll=(ScrollView)body.getParent();
        thread=a.box(true);controls=a.box(true);
    }
    void close(){if(job!=null)job.stop();panel.dismiss();}
    void open(){
        panel.setOnDismissListener(d->{
            closed=true;
            if(job!=null)job.stop();
            a.studyPanel=null;
        });
        panel.show();
        a.put(body,a.caps("Bibbia CEI 2008"));a.space(body,6);
        a.put(body,a.center(verse.ref(),25,a.green,SERIF));a.space(body,10);
        paragraph(body,verse.text,19,a.ink,SERIF);
        a.put(body,a.chip("Pagina originale · "+verse.page,false,()->new Original(a).open(verse.page)));
        a.space(body,18);a.rule(body);a.space(body,16);
        TextView loading=a.center("Preparo la guida…",16,a.muted,BOLD);a.put(body,loading);
        a.worker.execute(()->{
            try{
                if(a.study==null)a.study=new Study(a.bible,a.getAssets().open("libri.txt"),
                        a.getAssets().open("letture.txt"),a.getAssets().open("rimandi.bin"));
                a.runOnUiThread(()->{
                    if(closed)return;
                    body.removeView(loading);guide();a.put(body,thread);a.put(body,controls);refresh();
                });
            }catch(Exception e){a.runOnUiThread(()->loading.setText("Guida non disponibile."));}
        });
    }
    private void paragraph(LinearLayout l,String text,int size,int color,Typeface font){
        TextView t=a.txt(text,size,color,font);
        t.setTextIsSelectable(true);t.setLineSpacing(a.dp(2),1.15f);
        a.put(l,t);a.space(l,12);
    }
    private void guide(){
        Study study=a.study;
        Study.Note note=study.note(verse);
        a.put(body,a.caps(study.exact(verse)?"Nota sul versetto":note!=null?"Un tema del passo":"Il libro in breve"));
        a.space(body,10);
        paragraph(body,note==null?study.book(verse):note.text,17,a.ink,Typeface.DEFAULT);
        LinearLayout more=a.box(true);
        TextView expand=a.chip("Contesto e rimandi  ↓",false,()->{});
        expand.setOnClickListener(clicked->{
            boolean show=more.getVisibility()!=View.VISIBLE;
            more.setVisibility(show?View.VISIBLE:View.GONE);
            expand.setText(show?"Nascondi contesto  ↑":"Contesto e rimandi  ↓");
        });
        a.put(body,expand);a.put(body,more);more.setVisibility(View.GONE);
        a.space(more,14);
        if(note!=null)paragraph(more,study.book(verse),16,a.muted,Typeface.DEFAULT);
        for(Bible.Verse v:study.nearby(index))if(v!=verse)source(more,v,"Nel capitolo");
        if(note!=null&&note.link!=index&&!study.nearby(index).contains(a.at(note.link)))source(more,a.at(note.link),"Da confrontare");
        Bible.Verse parallel=study.parallel(index);
        if(parallel!=null&&(note==null||parallel!=a.at(note.link)))source(more,parallel,"Parole in comune");
        a.space(body,18);a.rule(body);a.space(body,16);
        a.put(body,a.caps("Assistente AI · sul dispositivo"));a.space(body,10);
    }
    private void source(LinearLayout parent,Bible.Verse v,String label){
        paragraph(parent,label+" · "+v.ref(),15,a.green,BOLD);
        paragraph(parent,v.text,17,a.ink,SERIF);
        a.put(parent,a.chip("Apri pagina "+v.page,false,()->new Original(a).open(v.page)));
        a.space(parent,15);
    }
    void refresh(){
        if(closed||job!=null||a.study==null)return;
        if(question!=null)draft=question.getText().toString();
        controls.removeAllViews();
        StudyModel model=StudyModel.installedIn(a.getNoBackupFilesDir());
        if(model==null){
            paragraph(controls,"La guida è già disponibile offline. Per ricevere una spiegazione personalizzata o fare domande, scegli il modello adatto al telefono.",16,a.muted,Typeface.DEFAULT);
            a.put(controls,a.chip("Configura la chat offline",true,()->new ModelPanel(a).open()));
            return;
        }
        paragraph(controls,model.name+" · Verifica le risposte nel testo. L’AI può sbagliare e non è una fonte ufficiale della Chiesa.",14,a.muted,Typeface.DEFAULT);
        if(model!=StudyModel.MINI&&LocalAI.slow(a,model)){
            a.put(controls,a.chip("Risposte lente? Prova un modello più leggero",false,()->new ModelPanel(a).open()));
            a.space(controls,8);
        }
        if(thread.getChildCount()==0){
            a.put(controls,a.chip("Spiegamelo in parole semplici",true,()->ask(model,Study.SIMPLE)));
            a.space(controls,8);
            LinearLayout row=a.box(false);a.put(controls,row);
            a.add(row,a.chip("Nel contesto",false,()->ask(model,"Come si collega ai versetti vicini?")),0,WRAP,1);
            a.space(row,8);
            a.add(row,a.chip("Nella mia vita",false,()->ask(model,"Quale gesto concreto suggerisce oggi questo passo?")),0,WRAP,1);
            a.space(controls,10);
        }
        question=a.input("Chiedi qualcosa sul versetto…");question.setMaxLines(4);
        question.setFilters(new InputFilter[]{new InputFilter.LengthFilter(350)});
        question.setText(draft);question.setSelection(question.length());
        question.setImeOptions(EditorInfo.IME_ACTION_SEND);
        question.setOnEditorActionListener((t,id,e)->{
            if(id!=EditorInfo.IME_ACTION_SEND)return false;
            ask(model,question.getText().toString());return true;
        });
        a.put(controls,question);a.space(controls,9);
        a.put(controls,a.chip("Invia domanda",true,()->ask(model,question.getText().toString())));
        a.put(controls,a.option(R.drawable.ic_book,"Gestisci modello",()->new ModelPanel(a).open()));
    }
    private void bottom(){scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
    private void ask(StudyModel model,String q){
        q=q.trim();
        if(job!=null||closed)return;
        if(q.isEmpty()){question.setError("Scrivi una domanda.");return;}
        a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(question.getWindowToken(),0);
        String prompt=a.study.prompt(index,q,lastQuestion,lastReply,model==StudyModel.MINI);
        String text=q;
        question=null;draft="";
        controls.removeAllViews();
        TextView bubble=a.txt(text,16,a.green,BOLD);
        a.pad(bubble,14,12);bubble.setBackground(a.shape(a.soft,14));a.put(thread,bubble);
        a.space(thread,12);
        paragraph(thread,"Risposta AI · Può contenere errori",14,a.muted,BOLD);
        TextView answer=a.txt("Avvio di "+model.name+"…",17,a.ink,Typeface.DEFAULT);
        answer.setLineSpacing(a.dp(2),1.16f);a.put(thread,answer);a.space(thread,16);
        LocalAI work=new LocalAI();job=work;
        a.put(controls,a.chip("Interrompi",false,()->{work.stop();answer.setText("Interruzione…");}));
        panel.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        bottom();
        LocalAI.queue.execute(()->{
            String finalText;
            boolean ok=false;
            try{
                finalText=work.answer(a,model,prompt,part->a.runOnUiThread(()->{
                    if(!closed&&job==work&&!work.stopped){
                        boolean follow=scroll.getChildAt(0).getHeight()-scroll.getScrollY()-scroll.getHeight()<a.dp(70);
                        answer.setText(part);
                        if(follow)bottom();
                    }
                }));
                ok=true;
            }catch(CancellationException e){finalText="Risposta interrotta.";}
            catch(Exception|LinkageError|OutOfMemoryError e){
                finalText=e instanceof java.io.IOException?e.getMessage():"Risposta non disponibile. Prova il modello leggero.";
            }
            String result=finalText;boolean success=ok;
            a.runOnUiThread(()->{
                if(closed)return;
                job=null;
                panel.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                answer.setText(result);answer.setTextIsSelectable(true);
                if(success){lastQuestion=text;lastReply=result;}
                else draft=text;
                refresh();
            });
        });
    }
}
