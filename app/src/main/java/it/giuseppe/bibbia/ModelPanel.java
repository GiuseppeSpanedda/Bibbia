package it.giuseppe.bibbia;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.CancellationException;

import static it.giuseppe.bibbia.Surface.*;

final class ModelPanel {
    static final int IMPORT=670;
    private final MainActivity a;
    private final Surface.Panel panel;
    private final LinearLayout body;
    private final File dir;
    private LocalAI.Device device;
    private StudyModel choice;
    private LocalAI job;
    private boolean closed;
    ModelPanel(MainActivity a){
        this.a=a;
        panel=a.new Panel("Assistente AI offline");
        body=panel.content();a.pad(body,20,20);
        dir=a.getNoBackupFilesDir();
    }
    void open(){
        if(a.models!=null)return;
        a.models=this;
        panel.setOnDismissListener(x->{
            if(job!=null)job.stop();
            a.models=null;closed=true;
            if(a.studyPanel!=null)a.studyPanel.refresh();
        });
        panel.show();
        scan();
    }
    void close(){if(job!=null)job.stop();panel.dismiss();}
    private void scan(){
        body.removeAllViews();
        line("Verifico memoria, processore e spazio libero…",17,a.ink);
        LocalAI.queue.execute(()->{
            LocalAI.Device profile=new LocalAI.Device(a,true);
            a.runOnUiThread(()->{
                if(closed)return;
                device=profile;
                choice=profile.recommended;
                draw();
            });
        });
    }
    private void line(String s,int size,int color){
        TextView t=a.txt(s,size,color,Typeface.DEFAULT);
        t.setLineSpacing(a.dp(2),1.13f);a.put(body,t);a.space(body,10);
    }
    private void action(String label,boolean primary,Runnable task){
        a.put(body,a.chip(label,primary,task));a.space(body,9);
    }
    private void draw(){
        body.removeAllViews();
        StudyModel installed=StudyModel.installedIn(dir);
        a.put(body,a.caps("Sul tuo dispositivo"));a.space(body,12);
        line(device.info(),15,a.muted);
        if(installed!=null){
            line(installed.name+" · installato · "+installed.size(),18,a.green);
            if(LocalAI.slow(a,installed)&&installed!=StudyModel.MINI)
                line("L’ultima risposta è stata lenta. La scelta automatica tiene conto di questa prova.",15,a.muted);
            if(!device.supports(installed))line("Memoria disponibile insufficiente. Chiudi altre app e riprova.",15,a.muted);
            action("Rimuovi modello",false,()->new AlertDialog.Builder(a).setTitle("Rimuovere "+installed.name+"?")
                .setMessage("La guida offline rimane disponibile. Per la chat servirà installare di nuovo un modello.")
                .setPositiveButton("Rimuovi",(d,w)->{
                    if(!installed.file(dir).delete())a.toast("Rimozione non riuscita.");
                    scan();
                }).setNegativeButton("Annulla",null).show());
        }
        if(choice==null){
            line("Guida offline",20,a.green);
            line("Puoi leggere il contesto e consultare i rimandi senza installare nulla. Al momento nessun modello è adatto alle risorse disponibili.",16,a.ink);
            action("Ripeti il test",false,this::scan);
        }else{
            a.space(body,8);a.rule(body);a.space(body,16);
            a.put(body,a.caps(choice==device.recommended?"Scelta automatica":"Scelta manuale"));a.space(body,12);
            TextView title=a.txt(choice.label,25,a.green,SERIF);a.put(body,title);a.space(body,5);
            line(choice.name+" · "+choice.size(),17,a.ink);
            if(choice==StudyModel.MINI)line("Adatto a domande brevi. Il modello più piccolo può fraintendere testi complessi.",15,a.muted);
            else line("Un modello più grande può dare risposte più articolate, ma richiede più tempo e memoria.",15,a.muted);
            if(installed!=choice){
                String source=choice.ordinal()<2?"Unsloth":"Qwen";
                line("Download da Hugging Face ("+source+"). Usa il Wi-Fi. Dopo l’installazione la chat funziona anche in modalità aereo.",15,a.ink);
                if(installed!=null)line("Il nuovo modello sostituirà "+installed.name+" solo dopo la verifica.",15,a.muted);
                action((choice.part(dir).exists()?"Riprendi":"Scarica")+" · "+choice.size(),true,()->confirm(null));
                action("Usa un file dal dispositivo",false,this::chooseFile);
            }else action("Pronto · Chiudi",true,panel::dismiss);
            int options=0;
            for(StudyModel model:StudyModel.values())if(device.supports(model))options++;
            if(options>1){
                a.space(body,10);a.put(body,a.caps("Modelli compatibili"));a.space(body,10);
                for(StudyModel model:StudyModel.values())if(device.supports(model)){
                    String name=model==device.recommended?"Automatico · "+model.name:model.name;
                    action((model==choice?"✓  ":"")+name+" · "+model.size(),false,()->{
                        choice=model;draw();((ScrollView)body.getParent()).scrollTo(0,0);
                    });
                }
            }
        }
        for(StudyModel model:StudyModel.values())if(model.part(dir).exists()){
            action("Elimina download parziale · "+model.name,false,()->{
                if(!model.part(dir).delete())a.toast("Impossibile rimuovere il file.");
                scan();
            });
        }
        a.space(body,10);a.rule(body);a.space(body,15);
        line("Le domande e le risposte rimangono sul telefono. I messaggi vengono cancellati alla chiusura del versetto. Le risposte AI possono contenere errori.",15,a.muted);
        action("Modelli e licenze",false,this::licenses);
    }
    private void chooseFile(){
        new AlertDialog.Builder(a).setTitle("Modello dal PC")
            .setMessage("Copia in Download il file originale "+choice.filename+" ("+choice.size()+"). L’app ne verificherà l’integrità.")
            .setPositiveButton("Scegli file",(d,w)->{
                try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
                        .addCategory(Intent.CATEGORY_OPENABLE),IMPORT);}
                catch(ActivityNotFoundException e){a.toast("Selettore di file non disponibile.");}
            }).setNegativeButton("Annulla",null).show();
    }
    void importFile(Uri uri){if(!closed&&choice!=null&&job==null)confirm(uri);}
    private void confirm(Uri uri){
        StudyModel target=choice;
        String message=uri==null?"Scaricare "+target.size()+" da Hugging Face? Potrebbero essere usati dati mobili.":
            "Copiare e verificare "+target.filename+" nella memoria dell’app?";
        if(StudyModel.installedIn(dir)!=null)message+=" Il modello attuale verrà sostituito dopo la verifica.";
        new AlertDialog.Builder(a).setTitle(target.name).setMessage(message)
            .setPositiveButton(uri==null?"Scarica":"Installa",(d,w)->install(target,uri))
            .setNegativeButton("Annulla",null).show();
    }
    private void install(StudyModel target,Uri uri){
        if(job!=null||closed)return;
        LocalAI work=new LocalAI();job=work;
        body.removeAllViews();line(target.name,22,a.green);
        TextView progress=a.txt("Preparazione…",17,a.ink,BOLD);a.put(body,progress);a.space(body,14);
        line("Lascia aperta questa schermata. Il pulsante di chiusura interrompe l’operazione.",15,a.muted);
        action("Interrompi",false,()->{work.stop();progress.setText("Interruzione…");});
        panel.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LocalAI.queue.execute(()->{
            String result;
            try{
                work.install(a,target,uri,msg->a.runOnUiThread(()->{if(!closed&&!work.stopped)progress.setText(msg);}));
                result=target.name+" pronto per l’uso offline.";
            }catch(CancellationException e){result="Operazione interrotta.";}
            catch(Exception e){
                result=e instanceof IOException&&e.getMessage()!=null&&e.getMessage().startsWith("Scegli ")?e.getMessage():
                    (uri==null?"Download non riuscito. Controlla rete e spazio libero.":"File non valido o spazio insufficiente. Serve "+target.filename);
            }
            String message=result;
            a.runOnUiThread(()->{
                if(closed)return;
                panel.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                job=null;
                if(target.installed(dir)){a.toast(message);panel.dismiss();}
                else{
                    scan();
                    new AlertDialog.Builder(a).setTitle("Installazione").setMessage(message).setPositiveButton("Chiudi",null).show();
                }
            });
        });
    }
    private void licenses(){
        Surface.Panel p=a.new Panel("Modelli e licenze");
        LinearLayout l=p.content();a.pad(l,20,18);
        a.put(l,a.txt("Qwen3 · Alibaba Cloud · Apache 2.0\nPesi GGUF Q4_K_M di Unsloth (0.6B e 1.7B) e Qwen (4B e 8B).\nMotore llama.cpp b6500 · MIT",17,a.ink,BOLD));
        for(StudyModel m:StudyModel.values()){
            TextView url=a.txt(m.url,14,a.green,Typeface.DEFAULT);url.setTextIsSelectable(true);a.pad(url,0,10);a.put(l,url);
        }
        for(String file:new String[]{"LICENSE-llama.txt","LICENSE-Qwen.txt"}){
            try(BufferedReader r=new BufferedReader(new InputStreamReader(a.getAssets().open(file),"UTF-8"))){
                StringBuilder s=new StringBuilder();
                for(String row;(row=r.readLine())!=null;)s.append(row).append('\n');
                a.put(l,a.txt(s.toString(),14,a.muted,Typeface.DEFAULT));
            }catch(IOException e){a.toast("Licenza non disponibile.");}
        }
        p.show();
    }
}
