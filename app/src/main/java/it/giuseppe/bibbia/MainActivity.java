package it.giuseppe.bibbia;

import android.app.*;
import android.content.*;
import android.content.ClipboardManager;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import static it.giuseppe.bibbia.Bible.*;

public final class MainActivity extends Surface {
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    Bible bible;
    ListView reader;
    TextView title;
    ImageView bookmark;
    LinearLayout dock;
    Reading adapter;
    Speech speech;
    Study study;
    StudyPanel studyPanel;
    ModelPanel models;
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==ModelPanel.IMPORT&&models!=null&&result==RESULT_OK&&data!=null&&data.getData()!=null)
            models.importFile(data.getData());
    }
    ProgressBar preparing;
    int position, size, focus=-1;
    boolean sans;
    volatile int generation;
    static final int[] TINT={0,0xffFAE9AC,0xffD1E9D5,0xffF9DCD1};
    static final int[] NIGHT={0,0xff604E22,0xff24533D,0xff683E36};

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        size=prefs.getInt("size",21);sans=prefs.getBoolean("sans",false);
        TextView start=center("La Sacra Bibbia\nCEI 2008",26,green,SERIF);
        setContentView(start);
        worker.execute(()->{
            try {
                Bible data=((BibleApp)getApplication()).loadBible();
                runOnUiThread(()->{if(!isDestroyed()){bible=data;build();}});
            } catch(Exception e){runOnUiThread(()->start.setText("Impossibile aprire il testo CEI 2008."));}
        });
    }
    Verse at(int i){return bible.verses.get(i);}
    int count(){return bible.verses.size();}
    void build(){
        speech=((BibleApp)getApplication()).player(bible);
        position=bible.byReference.getOrDefault(prefs.getString("last",""),0);
        LinearLayout root=box(true);root.setBackgroundColor(bg);
        LinearLayout top=box(false);pad(top,10,5);
        LinearLayout target=box(false);space(target,9);
        title=txt("",19,green,BOLD);one(title);
        title.setCompoundDrawablePadding(dp(11));
        title.setCompoundDrawables(icon(R.drawable.ic_book,green,25),null,icon(R.drawable.ic_down,green,18),null);
        add(target,title,WRAP,48,0);
        action(target,()->chapters(at(position).chapter.book,null));
        add(top,target,0,WRAP,1);
        TextView style=center("Aa",23,ink,SERIF);style.setContentDescription("Aspetto e informazioni");action(style,this::settings);
        add(top,style,48,48,0);
        bookmark=button(R.drawable.ic_mark,"Segnalibro",green,()->toggleMark(activeVerse()));
        add(top,bookmark,48,48,0);put(root,top);rule(root);
        reader=list();reader.setScrollingCacheEnabled(false);
        adapter=new Reading();reader.setAdapter(adapter);
        add(root,reader,ALL,0,1);
        reader.setOnItemClickListener((p,v,i,id)->verseTools(i,null));
        reader.setOnScrollListener(new AbsListView.OnScrollListener(){
            public void onScrollStateChanged(AbsListView v,int state){
                if(state==SCROLL_STATE_TOUCH_SCROLL && focus>=0){focus=-1;refresh();}
                if(state==SCROLL_STATE_IDLE)remember();
            }
            public void onScroll(AbsListView v,int first,int visible,int total){
                if(visible>0){position=first;updateBar();}
            }
        });
        preparing=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        preparing.setIndeterminate(true);
        preparing.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(green));
        preparing.setContentDescription("Preparazione della voce");
        add(root,preparing,ALL,5,0);buffering(false);
        rule(root);dock=box(false);put(root,dock);navigation();
        setContentView(root);insets(getWindow(),root);
        reader.setSelectionFromTop(position,prefs.contains("last")?prefs.getInt("offset",0):0);updateBar();
        if(visible)speech.attach(this);
    }
    int activeVerse(){
        if(focus>=0)return focus;
        if(speech.current>=reader.getFirstVisiblePosition()&&speech.current<=reader.getLastVisiblePosition())
            return speech.current;
        return position;
    }
    void updateBar(){
        String s=at(position).chapter.name();
        if(!title.getText().toString().equals(s))title.setText(s);
        boolean saved=marked(activeVerse());
        if(!Boolean.valueOf(saved).equals(bookmark.getTag())){
            bookmark.setTag(saved);bookmark.setImageDrawable(icon(saved?R.drawable.ic_saved:R.drawable.ic_mark,saved?gold:green,24));
        }
        bookmark.setContentDescription((saved?"Rimuovi segnalibro da ":"Salva ")+at(activeVerse()).ref());
    }
    void tab(int iconId,String label,boolean selected,Runnable onClick){
        LinearLayout slot=box(true);slot.setGravity(MID);
        int color=selected?green:muted;
        ImageView image=new ImageView(this);image.setImageDrawable(icon(iconId,color,25));image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        add(slot,image,25,25,0);space(slot,5);
        TextView t=center(label,12,color,selected?BOLD:Typeface.DEFAULT);one(t);put(slot,t);
        slot.setContentDescription(label);slot.setSelected(selected);action(slot,onClick);
        add(dock,slot,0,68,1);
    }
    void navigation(){
        dock.removeAllViews();pad(dock,6,5);
        tab(R.drawable.ic_book,"Leggi",true,()->go(at(position).chapter.start));
        tab(R.drawable.ic_index,"Indice",false,this::index);
        LinearLayout slot=box(true);slot.setGravity(MID);
        ImageView play=button(R.drawable.ic_play,"Ascolta",bg,()->speech.start(activeVerse()));
        play.setContentDescription("Ascolta con una voce sintetica");
        play.setBackground(shape(green,30));play.setElevation(dp(2));
        add(slot,play,46,46,0);space(slot,3);put(slot,center("Ascolta",12,green,BOLD));
        slot.setOnClickListener(v->play.performClick());add(dock,slot,0,68,1);
        tab(R.drawable.ic_search,"Cerca",false,this::search);
        tab(R.drawable.ic_diary,"Diario",false,this::journal);
    }
    void buffering(boolean active){
        if(preparing!=null)preparing.setVisibility(active?View.VISIBLE:View.GONE);
    }
    void player(){
        dock.removeAllViews();pad(dock,7,9);
        TextView speed=center(speech.speedLabel(),14,green,BOLD);action(speed,speech::speed);
        add(dock,speed,54,48,0);
        add(dock,button(R.drawable.ic_prev,"Versetto precedente",green,()->speech.move(-1)),0,52,1);
        ImageView pause=button(speech.playing?R.drawable.ic_pause:R.drawable.ic_play,speech.playing?"Pausa":"Riprendi",bg,speech::toggle);
        pause.setBackground(shape(green,28));add(dock,pause,54,54,0);
        add(dock,button(R.drawable.ic_next,"Versetto successivo",green,()->speech.move(1)),0,52,1);
        add(dock,button(R.drawable.ic_voice,"Voci e ritmo",green,speech::settings),48,52,0);
        add(dock,button(R.drawable.ic_close,"Termina ascolto",green,speech::end),50,50,0);
    }
    int margin(){return Math.max(19,(int)((getResources().getConfiguration().screenWidthDp-600)/2f));}
    class Reading extends Rows {
        public int getCount(){return count();}
        public int getViewTypeCount(){return 3;}
        public int getItemViewType(int i){Chapter ch=at(i).chapter;return ch.start==i?(ch.first?2:1):0;}
        public View getView(int i,View old,ViewGroup parent){
            Verse v=at(i);Chapter ch=v.chapter;
            LinearLayout row=(LinearLayout)old;
            TextView body;
            if(row==null||ch.start==i){
                row=box(true);
                if(ch.start==i){
                    if(ch.first){
                        space(row,i==0?25:38);put(row,caps(ch.old?"Antico Testamento":"Nuovo Testamento"));
                        space(row,6);TextView book=center(ch.book,39,green,SERIF);pad(book,14,1);put(row,book);
                        ImageView art=new ImageView(MainActivity.this);art.setImageResource(R.drawable.colline);
                        art.setScaleType(ImageView.ScaleType.FIT_XY);
                        int height=Math.max(70,Math.min(155,(int)(getResources().getConfiguration().screenWidthDp*.26)));
                        add(row,art,ALL,height,0);
                    }
                    space(row,ch.first?23:33);
                    LinearLayout h=box(false);h.setGravity(MID);
                    for(int j=0;j<2;j++){
                        View bar=new View(MainActivity.this);bar.setBackgroundColor(gold);
                        h.addView(bar,dp(30),1);
                        if(j==0){TextView text=caps(ch.heading());pad(text,14,1);add(h,text,WRAP,WRAP,0);}
                    }
                    put(row,h);space(row,12);
                }
                body=txt("",size,ink,SERIF);
                body.setLineSpacing(dp(2),1.22f);
                body.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
                body.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
                row.setTag(body);put(row,body);
            } else body=(TextView)row.getTag();
            int x=margin();
            row.setPadding(0,0,0,i==count()-1?dp(60):0);
            body.setTextSize(size);body.setTypeface(sans?Typeface.DEFAULT:SERIF);
            body.setPadding(dp(x+4),dp(7),dp(x+4),dp(8));
            String prefix=v.number+(marked(i)?" ◆":"")+(!note(i).isEmpty()?" ✎":"");
            SpannableString s=new SpannableString(prefix+"\u00a0\u00a0"+v.text);
            s.setSpan(new ForegroundColorSpan(gold),0,prefix.length(),33);
            s.setSpan(new TypefaceSpan("sans-serif-medium"),0,prefix.length(),33);
            s.setSpan(new RelativeSizeSpan(.65f),0,prefix.length(),33);
            s.setSpan(new SuperscriptSpan(),0,prefix.length(),33);
            body.setText(s);
            int color=(mode==2?NIGHT:TINT)[highlight(i)];
            body.setBackgroundColor(i==focus||speech.current==i?soft:color);
            return row;
        }
    }
    void refresh(){adapter.notifyDataSetChanged();updateBar();}
    void go(int i){
        if(speech.current>=0)speech.end();
        focus=at(i).chapter.start==i?-1:i;
        // A jump is independent of the previous ListView anchor, even when the keyboard closes.
        reader.setAdapter(adapter);
        reader.setSelectionFromTop(i,0);
    }
    void follow(int i){
        focus=-1;refresh();
        if(i==reader.getFirstVisiblePosition()&&reader.getChildCount()>0&&reader.getChildAt(0).getTop()>=0)return;
        reader.setSelectionFromTop(i,0);
    }
    void followWord(int i,int offset){
        View row=reader.getChildAt(i-reader.getFirstVisiblePosition());
        if(row==null||!(row.getTag() instanceof TextView))return;
        TextView body=(TextView)row.getTag();
        Layout layout=body.getLayout();
        if(layout==null)return;
        int pos=body.length()-at(i).text.length()+offset;
        if(pos<0||pos>=body.length())return;
        int line=layout.getLineForOffset(pos);
        int top=row.getTop()+body.getTop()+body.getTotalPaddingTop();
        if(top+layout.getLineBottom(line)>reader.getHeight()){
            reader.scrollListBy(Math.max(0,top+layout.getLineTop(line)-dp(28)));
        }
    }
    boolean marked(int i){return prefs.getBoolean("m:"+at(i).ref(),false);}
    int highlight(int i){return prefs.getInt("h:"+at(i).ref(),0);}
    String note(int i){return prefs.getString("n:"+at(i).ref(),"");}
    void toggleMark(int i){
        boolean save=!marked(i);prefs.edit().putBoolean("m:"+at(i).ref(),save).apply();
        refresh();toast((save?"Salvato nel diario · ":"Segnalibro rimosso · ")+at(i).ref());
    }
    void remember(){
        if(speech!=null&&speech.current>=0){speech.savePosition();return;}
        if(reader!=null&&reader.getChildCount()>0)prefs.edit().putString("last",at(reader.getFirstVisiblePosition()).ref()).putInt("offset",reader.getChildAt(0).getTop()).apply();
    }
    @Override protected void onPause(){remember();super.onPause();}
    private boolean visible;
    @Override protected void onStart(){
        super.onStart();visible=true;
        if(speech!=null){
            // A stop from the lock screen can release the player while this window is hidden.
            speech=((BibleApp)getApplication()).player(bible);
            speech.attach(this);
        }
    }
    @Override protected void onStop(){
        visible=false;
        if(speech!=null)speech.detach(this);
        super.onStop();
    }
    @Override protected void onDestroy(){
        if(models!=null)models.close();
        if(studyPanel!=null)studyPanel.close();
        generation++;worker.shutdownNow();
        if(speech!=null){
            speech.detach(this);
            if(speech.picker!=null&&speech.picker.a==this)speech.picker.panel.dismiss();
            ((BibleApp)getApplication()).discardIdlePlayer();
        }
        super.onDestroy();
    }
    void index(){
        Panel p=new Panel("Indice");
        LinearLayout filters=box(false);pad(filters,14,12);put(p.root,filters);
        ListView books=list();add(p.root,books,ALL,0,1);
        ArrayList<String> names=new ArrayList<>();
        boolean[] old={at(position).chapter.old};
        Rows rows=new Rows(){
            public int getCount(){return names.size();}
            public View getView(int i,View unused,ViewGroup parent){
                String name=names.get(i);
                LinearLayout l=box(false);pad(l,22,17);
                boolean here=at(position).chapter.book.equals(name);
                if(here)l.setBackgroundColor(soft);
                add(l,txt(name,21,here?green:ink,SERIF),0,WRAP,1);
                int n=bible.books.get(name).size()-(name.equals("Siracide")?1:0);
                TextView t=txt(n+" cap.",14,muted,Typeface.DEFAULT);
                t.setCompoundDrawables(null,null,icon(R.drawable.ic_right,gold,18),null);t.setCompoundDrawablePadding(dp(9));l.addView(t);
                return l;
            }
        };
        books.setAdapter(rows);
        Runnable show=new Runnable(){public void run(){
            filters.removeAllViews();names.clear();
            for(String b:bible.books.keySet())if(bible.books.get(b).get(0).old==old[0])names.add(b);
            for(boolean item:new boolean[]{true,false}){
                if(!item)space(filters,8);
                add(filters,chip(item?"Antico Testamento":"Nuovo Testamento",old[0]==item,()->{old[0]=item;run();}),0,WRAP,1);
            }
            rows.notifyDataSetChanged();books.setSelection(0);
        }};
        show.run();books.setSelection(Math.max(0,names.indexOf(at(position).chapter.book)-2));
        books.setOnItemClickListener((v,row,i,id)->chapters(names.get(i),p));p.show();
    }
    void chapters(String name,Panel index){
        Panel p=new Panel(name);
        LinearLayout l=p.content();pad(l,16,10);
        put(l,option(R.drawable.ic_back,"Tutti i libri",()->{p.dismiss();if(index==null)index();}));
        space(l,8);put(l,caps(name.equals("Salmi")?"Scegli il salmo":"Scegli il capitolo"));space(l,12);
        int cols=Math.max(3,Math.min(9,(getResources().getConfiguration().screenWidthDp-32)/60));
        LinearLayout row=null;int k=0;
        for(Chapter ch:bible.books.get(name)){
            Runnable open=()->{p.dismiss();if(index!=null)index.dismiss();go(ch.start);};
            if(ch.number.equals("Prologo")){put(l,chip("Prologo",false,open));continue;}
            if(k++%cols==0){row=box(false);pad(row,0,4);put(l,row);}
            if(row.getChildCount()>0)space(row,7);
            add(row,chip(ch.number,ch==at(position).chapter,open),0,WRAP,1);
        }
        while(k++%cols!=0){space(row,7);add(row,new View(this),0,1,1);}
        p.show();
    }
    class Results extends Rows {
        ArrayList<Integer> hits=new ArrayList<>();
        boolean showNote;
        public int getCount(){return hits.size();}
        public View getView(int i,View old,ViewGroup parent){
            int id=hits.get(i);Verse v=at(id);
            LinearLayout l=box(true);pad(l,21,14);
            TextView ref=txt(v.ref(),16,green,BOLD);
            if(marked(id))ref.setCompoundDrawables(null,null,icon(R.drawable.ic_saved,gold,18),null);
            put(l,ref);space(l,6);
            TextView excerpt=txt(v.text,18,ink,SERIF);excerpt.setLineSpacing(dp(2),1.1f);excerpt.setMaxLines(5);excerpt.setEllipsize(TextUtils.TruncateAt.END);
            excerpt.setBackgroundColor((mode==2?NIGHT:TINT)[highlight(id)]);put(l,excerpt);
            if(showNote&&!note(id).isEmpty()){
                space(l,7);TextView n=txt(note(id),16,muted,Typeface.DEFAULT);n.setMaxLines(4);put(l,n);
            }
            space(l,14);rule(l);return l;
        }
    }
    void search(){
        Panel p=new Panel("Cerca nella Bibbia");
        LinearLayout wrap=box(true);pad(wrap,16,14);
        EditText query=input("Parola, frase o Giovanni 3,16");query.setSingleLine(true);put(wrap,query);space(wrap,12);
        TextView status=txt("Cerca in tutti i libri, anche senza accenti.",14,muted,Typeface.DEFAULT);put(wrap,status);put(p.root,wrap);
        ListView list=list();Results results=new Results();list.setAdapter(results);add(p.root,list,ALL,0,1);
        list.setOnItemClickListener((parent,v,i,id)->{p.dismiss();go(results.hits.get(i));});
        observe(query,value->{
            int task=++generation;
            String q=normalize(value).replaceAll("\\s*[:,]\\s*",",").replaceFirst("^salmo (?=\\d)","salmi ");
            results.hits.clear();results.notifyDataSetChanged();
            if(q.isEmpty()){status.setText("Cerca in tutti i libri, anche senza accenti.");return;}
            status.setText("Ricerca in corso…");
            query.postDelayed(()->{
                if(task!=generation||isDestroyed())return;
                worker.execute(()->{
                    ArrayList<Integer> found=new ArrayList<>();
                    boolean reference=q.matches(".*\\d.*");
                    if(reference){
                        String[] parts=q.split(",",2);
                        for(ArrayList<Chapter> chapters:bible.books.values())for(Chapter c:chapters){
                            String name=normalize(c.name());
                            if(!name.equals(parts[0])&&!name.replace(" (greco)","").equals(parts[0]))continue;
                            for(int i=c.start;i<c.end;i++){
                                String n=at(i).number.replace("[","").replace("]","");
                                if(parts.length==1||parts[1].equals(n))found.add(i);
                            }
                        }
                    }else for(int i=0;i<count();i++){
                        if((i%128)==0&&task!=generation)return;
                        if(at(i).matches(q))found.add(i);
                    }
                    runOnUiThread(()->{
                        if(task!=generation||!p.isShowing())return;
                        results.hits=found;results.notifyDataSetChanged();list.setSelection(0);
                        status.setText(found.isEmpty()?"Nessun risultato. Prova con un’altra parola.":found.size()==1?"1 versetto":found.size()+" versetti");
                    });
                });
            },200);
        });
        p.setOnDismissListener(d->generation++);p.show();query.requestFocus();
        p.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    void journal(){
        Panel p=new Panel("Il mio diario");
        LinearLayout filters=box(false);pad(filters,12,12);put(p.root,filters);
        TextView empty=center("Tocca un versetto durante la lettura per aggiungere un segnalibro, un colore o una nota.",18,muted,SERIF);pad(empty,28,40);put(p.root,empty);
        ListView list=list();Results results=new Results();results.showNote=true;list.setAdapter(results);add(p.root,list,ALL,0,1);
        int[] filter={0};
        String[] labels={"Tutto","Salvati","Colori","Note"};
        Runnable fill=new Runnable(){public void run(){
            filters.removeAllViews();results.hits.clear();
            for(int i=0;i<labels.length;i++){
                final int k=i;if(i>0)space(filters,5);
                add(filters,chip(labels[i],i==filter[0],()->{filter[0]=k;run();}),0,WRAP,1);
            }
            TreeSet<Integer> set=new TreeSet<>();
            for(String key:prefs.getAll().keySet()){
                if(key.length()<3||key.charAt(1)!=':')continue;
                Integer id=bible.byReference.get(key.substring(2));
                if(id==null)continue;
                if((marked(id)&&(filter[0]==0||filter[0]==1))||(highlight(id)>0&&(filter[0]==0||filter[0]==2))||
                   (!note(id).isEmpty()&&(filter[0]==0||filter[0]==3)))set.add(id);
            }
            results.hits.addAll(set);results.notifyDataSetChanged();empty.setVisibility(set.isEmpty()?View.VISIBLE:View.GONE);
        }};
        fill.run();p.root.setTag(fill);
        list.setOnItemClickListener((parent,row,i,id)->verseTools(results.hits.get(i),p));
        p.show();
    }
    void verseTools(int i,Panel journal){
        Verse v=at(i);Panel p=new Panel(v.ref());LinearLayout l=p.content();
        TextView quote=txt(v.text,20,ink,SERIF);quote.setLineSpacing(dp(2),1.16f);pad(quote,22,19);
        quote.setTextIsSelectable(true);put(l,quote);
        if(!v.text.equals("—")){
            LinearLayout studyRow=box(true);pad(studyRow,20,6);put(l,studyRow);
            put(studyRow,chip("Spiega il versetto · AI",true,()->{
                if(studyPanel==null)studyPanel=new StudyPanel(this,i);
                studyPanel.open();
            }));
            space(l,8);
        }
        if(journal!=null)put(l,option(R.drawable.ic_book,"Leggi nel capitolo",()->{p.dismiss();journal.dismiss();go(i);}));
        rule(l);
        TextView mark=option(R.drawable.ic_mark,"Aggiungi segnalibro",()->{});
        Runnable syncMark=()->{
            mark.setText(marked(i)?"Rimuovi segnalibro":"Aggiungi segnalibro");
            mark.setCompoundDrawables(icon(marked(i)?R.drawable.ic_saved:R.drawable.ic_mark,green,22),null,null,null);
        };
        syncMark.run();mark.setOnClickListener(view->{toggleMark(i);syncMark.run();});
        put(l,mark);
        TextView[] dots=new TextView[4];
        if(journal!=null)p.setOnDismissListener(d->((Runnable)journal.root.getTag()).run());
        LinearLayout colors=box(false);pad(colors,20,6);put(l,colors);
        add(colors,txt("Evidenzia",16,ink,BOLD),0,WRAP,1);
        String[] labels={"Rimuovi colore","Giallo","Verde","Rosa"};
        for(int k=0;k<4;k++){
            final int h=k;
            TextView t=center(k==0?"×":highlight(i)==k?"✓":"",22,k==0?muted:0xff24382d,BOLD);
            t.setBackground(shape(k==0?soft:TINT[k],22));t.setContentDescription(labels[k]);
            dots[k]=t;
            action(t,()->{
                prefs.edit().putInt("h:"+v.ref(),h).apply();refresh();
                for(int j=1;j<4;j++)dots[j].setText(j==h?"✓":"");
            });
            space(colors,5);add(colors,t,40,40,0);
        }
        LinearLayout form=box(true);pad(form,20,16);put(l,form);
        EditText n=input("La mia riflessione…");n.setMinLines(3);n.setGravity(Gravity.TOP);n.setText(note(i));put(form,n);space(form,9);
        put(form,chip("Salva nota",true,()->{
            String text=n.getText().toString().trim();prefs.edit().putString("n:"+v.ref(),text).apply();refresh();p.dismiss();toast(text.isEmpty()?"Nota rimossa":"Nota salvata nel diario");
        }));
        put(l,option(R.drawable.ic_copy,"Copia versetto",()->{
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(v.ref(),v.text+"\n"+v.ref()+" · CEI 2008"));p.dismiss();
        }));
        put(l,option(R.drawable.ic_play,"Ascolta da qui",()->{p.dismiss();if(journal!=null)journal.dismiss();speech.start(i);}));
        put(l,option(R.drawable.ic_page,"Pagina originale · "+v.page,()->new Original(this).open(v.page)));
        p.show();
    }
    void settings(){
        Panel p=new Panel("Lettura");LinearLayout l=p.content();pad(l,20,18);
        put(l,caps("Dimensione del testo"));space(l,12);
        LinearLayout row=box(false);put(l,row);
        TextView amount=center(size+" sp",17,ink,BOLD);
        TextView sample=txt("In principio Dio creò il cielo e la terra.",size,ink,sans?Typeface.DEFAULT:SERIF);
        Runnable restyle=()->{
            prefs.edit().putInt("size",size).putBoolean("sans",sans).apply();
            amount.setText(size+" sp");sample.setTextSize(size);sample.setTypeface(sans?Typeface.DEFAULT:SERIF);refresh();
        };
        add(row,chip("A −",false,()->{size=Math.max(15,size-2);restyle.run();}),0,WRAP,1);
        add(row,amount,0,WRAP,1);
        add(row,chip("A +",false,()->{size=Math.min(39,size+2);restyle.run();}),0,WRAP,1);
        pad(sample,4,19);put(l,sample);LinearLayout fonts=box(false);put(l,fonts);
        Runnable type=new Runnable(){public void run(){
            fonts.removeAllViews();
            add(fonts,chip("Classico",!sans,()->{sans=false;restyle.run();run();}),0,WRAP,1);
            space(fonts,8);add(fonts,chip("Moderno",sans,()->{sans=true;restyle.run();run();}),0,WRAP,1);
        }};type.run();
        space(l,25);put(l,caps("Sfondo"));space(l,10);
        LinearLayout themes=box(false);put(l,themes);
        String[] names={"Avorio","Seppia","Notte"};
        for(int k=0;k<3;k++){
            final int m=k;if(k!=0)space(themes,7);
            add(themes,chip(names[k],m==mode,()->{
                if(mode!=m){remember();prefs.edit().putInt("mode",m).apply();p.dismiss();recreate();}
            }),0,WRAP,1);
        }
        space(l,22);rule(l);
        put(l,option(R.drawable.ic_voice,"Voci e ritmo",()->{p.dismiss();speech.settings();}));
        put(l,option(R.drawable.ic_book,"Assistente AI offline",()->new ModelPanel(this).open()));
        put(l,option(R.drawable.ic_page,"Sfoglia il PDF originale",()->new Original(this).open(at(position).page)));
        rule(l);space(l,18);
        TextView about=txt("La Sacra Bibbia · CEI 2008",21,green,SERIF);put(l,about);space(l,9);
        TextView credits=txt("Versione ufficiale della Conferenza Episcopale Italiana. Fonte del PDF fornito: Preghiamo.org. Diffusione gratuita. Vietata la commercializzazione.\n\nIl testo è stato adattato allo schermo. Per verificare impaginazione, note e varianti, tocca un versetto e apri la pagina originale. I numeri tra parentesi quadre seguiti da un trattino corrispondono ai riferimenti senza testo nell’edizione.\n\nLe note e i segnalibri restano su questo dispositivo.",15,muted,Typeface.DEFAULT);
        credits.setLineSpacing(dp(2),1.12f);put(l,credits);space(l,14);
        put(l,txt("L’ascolto continua anche a schermo spento. Usa i comandi nella schermata di blocco per mettere in pausa, riprendere o cambiare versetto.\n\nIn Voci e ritmo puoi provare Nicola, Sara, Voce 5 e Voce 10. Tutte e quattro sono incluse e funzionano senza rete. La sintesi può sbagliare la pronuncia o saltare parole.",15,muted,Typeface.DEFAULT));
        put(l,option(R.drawable.ic_page,"Licenze delle voci",this::licenses));p.show();
    }
    void licenses(){
        Panel panel=new Panel("Licenze delle voci");
        LinearLayout l=panel.content();pad(l,20,16);
        put(l,txt("Nicola e Sara · Kokoro 82M di hexgrad, versione ONNX INT8 di onnx-community. Apache 2.0.\nhttps://huggingface.co/hexgrad/Kokoro-82M\n\nVoce 5 e Voce 10 · Supertonic 3 di Supertone. Modello INT8 distribuito da sherpa-onnx. L’uso del modello è soggetto alla licenza Open RAIL-M e alle restrizioni del suo allegato A. Le voci sono generate artificialmente.\n\nONNX Runtime 1.23.2 · Microsoft",16,ink,BOLD));
        for(String file:new String[]{"italiano/LICENSE-Kokoro","voci/LICENSE-Supertonic","voci/LICENSE-esempio","voci/LICENSE-ORT"}){
            try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(
                    getAssets().open(file+".txt"),java.nio.charset.StandardCharsets.UTF_8))){
                StringBuilder body=new StringBuilder();
                for(String s;(s=in.readLine())!=null;)body.append(s).append('\n');
                space(l,18);rule(l);space(l,18);put(l,txt(body.toString(),15,ink,null));
            }catch(java.io.IOException e){toast("Licenza non disponibile");}
        }
        panel.show();
    }
}
