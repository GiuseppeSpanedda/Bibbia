package it.giuseppe.bibbia;
import java.io.*;

public class CheckStudy {
    public static void main(String[] args)throws Exception{
        String base="app/src/main/assets/";
        Bible bible=new Bible(new FileInputStream(base+"verses.tsv"));
        Study study=new Study(bible,new FileInputStream(base+"libri.txt"),new FileInputStream(base+"letture.txt"),new FileInputStream(base+"rimandi.bin"));
        int n=0;
        for(Bible.Verse v:bible.verses){
            if(study.book(v)==null)throw new AssertionError();
            if(study.note(v)!=null)n++;
        }
        int i=bible.byReference.get("Salmi 23,1");
        if(!study.prompt(i,"Spiega i versetti vicini","","",false).contains("Salmi 23,4"))throw new AssertionError();
        File d=new File("tmp/empty-study");
        int[] ram={2000,3300,5500,7500,11000};
        for(int k=0;k<ram.length;k++){
            StudyModel actual=StudyModel.best(d,ram[k],ram[k]-1000,9000000000L,8,3);
            if(actual!=(k==0?null:StudyModel.values()[k-1]))throw new AssertionError("RAM "+ram[k]);
        }
        if(StudyModel.best(d,11000,7200,600000000,8,3)!=null||
           StudyModel.best(d,11000,7200,9000000000L,8,0)!=StudyModel.MINI||
           StudyModel.best(d,11000,500,9000000000L,8,3)!=null)throw new AssertionError();
        System.out.println("OK: "+bible.verses.size()+" righe, "+n+" con nota o tema. Profili verificati.");
    }
}
