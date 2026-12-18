package it.giuseppe.bibbia;

import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.regex.Pattern;

final class Bible {
    static class Chapter {
        final String book, number;
        final boolean first, old;
        final int start;
        int end;
        Chapter(String book,String number,int start, boolean first,boolean old) {
            this.book=book; this.number=number; this.start=start; this.first=first; this.old=old;
        }
        String name(){return book+" "+number;}
        String heading(){return number.equals("Prologo")?number:(book.equals("Salmi")?"Salmo ":"Capitolo ")+number;}
    }
    static class Verse {
        final Chapter chapter;
        final String number,text;
        final int page;
        String search;
        Verse(Chapter ch,String n,String t,int p){ chapter=ch; number=n; text=t; page=p; }
        String ref(){return chapter.name()+(number.equals("–")?"":","+number);}
        boolean matches(String query){
            if(search==null)search=normalize(text);
            return search.contains(query);
        }
    }
    final ArrayList<Verse> verses = new ArrayList<>(36000);
    final HashMap<String,Integer> byReference = new HashMap<>(48000);
    final LinkedHashMap<String,ArrayList<Chapter>> books = new LinkedHashMap<>();
    private static final Pattern accents=Pattern.compile("\\p{M}+");
    static String normalize(String s) {
        return accents.matcher(Normalizer.normalize(s.toLowerCase(Locale.ITALIAN), Normalizer.Form.NFD)).replaceAll("").replace('’','\'').trim();
    }
    Bible(InputStream in) throws IOException {
        boolean old=true;
        Chapter ch=null;
        try(BufferedReader br=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))) {
            for(String line;(line=br.readLine())!=null;){
                String[] a=line.split("\t",5);
                if(ch==null || !ch.book.equals(a[0]) || !ch.number.equals(a[1])){
                    if(a[0].equals("Matteo")) old=false;
                    boolean first=!books.containsKey(a[0]);
                    ch=new Chapter(a[0],a[1],verses.size(),first,old);
                    books.computeIfAbsent(a[0],k->new ArrayList<>()).add(ch);
                }
                Verse verse=new Verse(ch,a[2],a[4],Integer.parseInt(a[3]));
                if(byReference.put(verse.ref(),verses.size())!=null)throw new IOException("Riferimento duplicato");
                verses.add(verse);
                ch.end=verses.size();
            }
        }
        if(verses.size()!=35727 || books.size()!=74)throw new IOException("Archivio incompleto");
    }
}
