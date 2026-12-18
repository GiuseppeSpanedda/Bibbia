package it.giuseppe.bibbia;

import java.io.FileInputStream;
import java.text.Normalizer;

public class CheckPronunciation {
    private static void check(String original,String expected){
        String actual=Pronunciation.forSpeech(original);
        if(!actual.equals(expected))throw new AssertionError(actual);
    }
    private static String plain(String line){
        return Normalizer.normalize(line,Normalizer.Form.NFD).replaceAll("\\p{M}","");
    }
    public static void main(String[] args) throws Exception {
        check("Davide a Nazaret","Dàvide a Nàzaret");
        check("Chi legge la legge","Chi lègge la légge");
        check("chi la legge","chi la lègge");
        check("àncora e ancora, prìncipi e princìpi","àncora e ancora, prìncipi e princìpi");
        Bible bible=new Bible(new FileInputStream("app/src/main/assets/verses.tsv"));
        int changed=0,parts=0;
        for(Bible.Verse v:bible.verses){
            String line=Pronunciation.forSpeech(v.text);
            if(!line.equals(v.text))changed++;
            if(line.length()!=v.text.length() || !plain(line).equals(plain(v.text)) ||
                    !Pronunciation.forSpeech(line).equals(line))throw new AssertionError(v.ref());
            if(line.equals("—"))continue;
            for(int pos=0;pos<line.length();){
                int end=Pronunciation.boundary(v.text,pos);
                if(end<=pos || end-pos>128 || (end!=line.length() && line.charAt(end-1)!=' ')
                        || line.substring(pos,end).trim().isEmpty())throw new AssertionError(v.ref());
                pos=end;
                parts++;
            }
        }
        System.out.printf("OK: %d righe, %d con correzioni, %d segmenti.%n",bible.verses.size(),changed,parts);
    }
}
