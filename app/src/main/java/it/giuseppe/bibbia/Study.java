package it.giuseppe.bibbia;

import java.io.*;
import java.util.*;
import static it.giuseppe.bibbia.Bible.*;

/** Editorial material is separate from the CEI text. Links resolve against this edition. */
final class Study {
    static final class Note {
        final String text;
        final int link;
        Note(String text,int link){this.text=text;this.link=link;}
    }
    private final Map<String,String> books=new HashMap<>();
    private final Map<String,Note> themes=new HashMap<>(),specific=new HashMap<>();
    final Bible bible;
    private final int[] links;
    private static List<String[]> rows(InputStream data)throws IOException{
        ArrayList<String[]> list=new ArrayList<>();
        try(BufferedReader br=new BufferedReader(new InputStreamReader(data,"UTF-8"))){
            for(String s;(s=br.readLine())!=null;)if(!s.isEmpty())list.add(s.split("\\|"));
        }
        return list;
    }
    Study(Bible bible,InputStream intro,InputStream notes,InputStream parallels)throws IOException{
        this.bible=bible;
        links=new int[bible.verses.size()];
        try(DataInputStream data=new DataInputStream(parallels)){
            for(int i=0;i<links.length;i++){
                int link=Integer.reverseBytes(data.readInt());
                if(link< -1||link>=links.length||link==i)throw new IOException("Rimando non valido");
                links[i]=link;
            }
        }
        for(String[] r:rows(intro))books.put(r[0],r[1]);
        if(!books.keySet().equals(bible.books.keySet()))throw new IOException("Indice libri");
        for(String[] r:rows(notes)){
            Integer index=bible.byReference.get(r[1]);
            if(index==null)throw new IOException(r[1]);
            Note note=new Note(r[2],index);
            if(r[0].startsWith("@")){
                String ref=r[0].substring(1);
                if(!bible.byReference.containsKey(ref))throw new IOException(ref);
                specific.put(ref,note);
            }else for(String word:r[0].split(" "))themes.put(normalize(word),note);
        }
    }
    String book(Verse v){return books.get(v.chapter.book);}
    Note topic(String text){
        for(String word:normalize(text).split("[^a-z]+")){
            Note n=themes.get(word);
            if(n!=null)return n;
        }
        return null;
    }
    Note note(Verse v){
        Note n=specific.get(v.ref());
        return n==null?topic(v.text):n;
    }
    boolean exact(Verse v){return specific.containsKey(v.ref());}
    Verse parallel(int index){return links[index]<0?null:bible.verses.get(links[index]);}
    List<Verse> nearby(int index){
        List<Verse> result=new ArrayList<>();
        Chapter ch=bible.verses.get(index).chapter;
        for(int i=Math.max(index-1,ch.start);i<Math.min(index+2,ch.end);i++){
            Verse v=bible.verses.get(i);
            if(!v.text.equals("—"))result.add(v);
        }
        return result;
    }
    static String clip(String s,int max){
        if(s.length()<=max)return s;
        return s.substring(0,max-1)+"…";
    }
    private static String safe(String s){return s.replace('<','‹').replace('>','›');}
    String prompt(int index,String question,String lastQuestion,String lastReply,boolean small){
        Verse selected=bible.verses.get(index);
        StringBuilder p=new StringBuilder("Testo biblico CEI 2008, ").append(selected.ref()).append("\n");
        p.append("«").append(clip(selected.text,820)).append("»\n\n");
        Note n=note(selected);
        if(n!=null)p.append(exact(selected)?"Spiegazione del versetto\n":"Nota tematica\n").append(n.text).append("\n");
        else p.append("Introduzione al libro\n").append(book(selected)).append("\n");
        boolean detail=!exact(selected)||normalize(question).contains("vicini")||!lastQuestion.isEmpty();
        if(detail){
            for(Verse v:nearby(index))if(v!=selected)
                p.append(v.ref()).append(" «").append(clip(v.text,210)).append("»\n");
        }
        Note extra=topic(question);
        if(extra==null)extra=n;
        if(extra==null&&parallel(index)!=null){
            Verse v=parallel(index);
            p.append("Passo con parole simili: ").append(v.ref()).append(" «").append(clip(v.text,180)).append("»\n");
        }else if(extra!=null&&extra.link!=index&&(detail||extra!=n)){
            Verse v=bible.verses.get(extra.link);
            if(!nearby(index).contains(v))
                p.append("Vedi anche ").append(v.ref()).append(" «").append(clip(v.text,200)).append("»\n");
        }
        String conversation="";
        if(!lastQuestion.isEmpty()){
            conversation="<|im_start|>user\n"+safe(clip(lastQuestion,140))+"<|im_end|>\n";
            conversation+="<|im_start|>assistant\n"+safe(clip(lastReply,small?110:280))+"<|im_end|>\n";
        }
        String task=exact(selected)&&question.equals(SIMPLE)
                ?"Riformula la spiegazione fornita in due frasi semplici, mantenendo lo stesso significato. Non aggiungere interpretazioni."
                :clip(question,350);
        return "<|im_start|>system\nSei una guida alla Bibbia cattolica. Scrivi un breve paragrafo in italiano semplice. "
            +"Rispetta il senso delle note e distingui chi parla, a chi si rivolge e chi compie le azioni. "
            +"Se il testo non basta o la domanda è fuori tema, dichiaralo. Non inventare citazioni.<|im_end|>\n"
            +conversation+"<|im_start|>user\n"+safe(p.toString())+"\n"+safe(task)
            +"<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
    }
    static final String SIMPLE="Qual è il significato di questo versetto?";
}
