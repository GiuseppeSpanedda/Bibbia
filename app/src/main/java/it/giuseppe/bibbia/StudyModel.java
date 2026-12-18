package it.giuseppe.bibbia;

import java.io.File;
import java.util.Locale;

/** Fixed, single-file Q4_K_M weights. Sizes are bytes, RAM thresholds are MiB. */
enum StudyModel {
    MINI("0.6","Leggero",396705472L,3000,760,
        "50968a4468ef4233ed78cd7c3de230dd1d61a56b","ac2d97712095a558e31573f62f466a3f9d93990898b0ec79d7c974c1780d524a"),
    SMALL("1.7","Equilibrato",1107409472L,3650,1620,
        "d7f544eead698dbd1f15126ef60b45a1e1933222","b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897"),
    MEDIUM("4","Avanzato",2497280256L,6800,3200,
        "bc640142c66e1fdd12af0bd68f40445458f3869b","7485fe6f11af29433bc51cab58009521f205840f5b4ae3a32fa7f92e8534fdf5"),
    LARGE("8","Massima qualità",5027783488L,10240,6050,
        "7c41481f57cb95916b40956ab2f0b139b296d974","d98cdcbd03e17ce47681435b5150e34c1417f50b5c0019dd560e4882c5745785");

    final String name,label,url,hash,filename;
    final long bytes;
    final int ram,available;
    StudyModel(String scale,String label,long bytes,int ram,int available,String revision,String hash){
        name="Qwen3-"+scale+"B";
        this.label=label;this.bytes=bytes;this.ram=ram;this.available=available;this.hash=hash;
        filename=name+"-Q4_K_M.gguf";
        String org=bytes<2000000000L?"unsloth":"Qwen";
        url="https://huggingface.co/"+org+"/"+name+"-GGUF/resolve/"+revision+"/"+filename;
    }
    String size(){
        return bytes<1000000000L?Math.round(bytes/1e6)+" MB":String.format(Locale.ITALY,"%.2f GB",bytes/1e9);
    }
    File file(File dir){return new File(dir,filename);}
    File part(File dir){return new File(dir,filename+".part");}
    boolean installed(File dir){return file(dir).length()==bytes;}
    boolean fits(File dir,long free){
        return installed(dir)||free>=bytes-Math.min(bytes,part(dir).length())+350000000L;
    }
    static StudyModel installedIn(File dir){
        for(StudyModel model:values())if(model.installed(dir))return model;
        return null;
    }
    static StudyModel best(File dir,int total,int spare,long free,int cores,int speed){
        StudyModel choice=null;
        for(StudyModel model:values()){
            if(total<model.ram||spare<model.available||!model.fits(dir,free))continue;
            if(model!=MINI&&(cores<4||speed<model.ordinal()))continue;
            choice=model;
        }
        return choice;
    }
}
