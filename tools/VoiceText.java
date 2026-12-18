package it.giuseppe.bibbia;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Share the reader's exact character offsets and stress hints with the offline encoders. */
public class VoiceText {
    private static void write(Writer out,int n,String text)throws IOException {
        String spoken=Pronunciation.forSpeech(text);
        for(int pos=0;pos<text.length();){
            int end=Pronunciation.boundary(text,pos);
            out.write(n+"\t"+pos+"\t"+text.substring(pos,end).trim()+"\t"+spoken.substring(pos,end).trim()+"\n");
            pos=end;
        }
    }
    public static void main(String[] args)throws Exception{
        Bible bible=new Bible(new FileInputStream("app/src/main/assets/verses.tsv"));
        try(Writer out=Files.newBufferedWriter(Paths.get("tmp/mobile/text.tsv"),StandardCharsets.UTF_8)){
            int n=0;
            for(Bible.Verse v:bible.verses)write(out,n++,v.text);
            int i=bible.byReference.get("Salmi 23,1");
            write(out,n++,bible.verses.get(i).text.split("\\. ",3)[2]);
            write(out,n,bible.verses.get(i+1).text);
        }
    }
}
