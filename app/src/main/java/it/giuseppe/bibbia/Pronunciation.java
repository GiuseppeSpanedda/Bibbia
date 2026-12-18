package it.giuseppe.bibbia;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

/** Stress hints affect synthesis only. All replacements preserve UTF-16 offsets. */
final class Pronunciation {
    private static final Pattern WORD=Pattern.compile("\\p{L}+");
    private static final Map<String,String> names=new HashMap<>();
    private static final Map<String,String> common=new HashMap<>();
    static {
        add(names,"Dàvide Abràmo Isàcco Giacòbbe Israèle Gerusalèmme Betlèmme Galilèa Giudèa "
                +"Giusèppe Giovànni Marìa Pàolo Pìetro Giàcomo Simóne Màrta Làzzaro "
                +"Mattèo Tommàso Andréa Zacchèo Gabrièle Elisabètta Maddaléna Natanaèle "
                +"Babilònia Giordàno Egìtto Bètel Nìnive Nàzaret "
                +"Gòlgota Gàlati Lìbano Èfeso Corìnto Tessalònica Macedònia "
                +"Salomóne Samuèle Beniamìno Danièle Isaìa Geremìa Ezechièle Elìa Elisèo "
                +"Ismaèle Zaccarìa Tobìa Ezechìa Giosìa Giòbbe Sansóne Arónne Faraóne "
                +"Eròde Pilàto Caìno Adàmo Àbele Satàna Assalónne Geroboàmo "
                +"Israelìti Filistèi Cananèi Farisèi Sadducèi Galilèi Egiziàni");
        add(common,"genealogìa unigènito spìrito tènebre àngelo àngeli discèpolo "
                +"discèpoli apòstolo apòstoli idòlatri idòlatra paràbola paràbole "
                +"vangèlo profèta profèti olocàusto altìssimo onnipotènte pacìfici "
                +"misericòrdia misericordióso sinagòga sinagòghe pòpolo pòpoli "
                +"sàbato ùltimo ùltimi ànima ànime glòria miràcolo miràcoli "
                +"princìpio testimóne testimóni beatitùdine beatitùdini");
    }
    private static void add(Map<String,String> dictionary,String words){
        for(String accented:words.split(" ")){
            String key=Normalizer.normalize(accented,Normalizer.Form.NFD).replaceAll("\\p{M}","");
            if(key.equals(accented)||key.length()!=accented.length()||dictionary.put(key,accented)!=null)
                throw new IllegalArgumentException(accented);
        }
    }
    static String forSpeech(String source){
        Matcher m=WORD.matcher(source);
        StringBuilder out=new StringBuilder(source);
        while(m.find()){
            String word=m.group(),fixed=names.get(word);
            if(fixed==null){
                String lower=word.toLowerCase(Locale.ITALIAN);
                fixed=common.get(lower);
                if(lower.equals("legge")&&m.start()>0){
                    String before=source.substring(Math.max(0,m.start()-12),m.start()).toLowerCase(Locale.ITALIAN);
                    if(before.matches(".*\\b(la|una|della|alla|nella|dalla|tua|sua|mia|questa|quella) $"))fixed="légge";
                    if(before.matches(".*\\b(chi|egli|lui|lei|si)( la)? $"))fixed="lègge";
                }
                if(fixed!=null&&Character.isUpperCase(word.charAt(0))){
                    fixed=Character.toUpperCase(fixed.charAt(0))+fixed.substring(1);
                }
            }
            if(fixed!=null)out.replace(m.start(),m.end(),fixed);
        }
        return out.toString();
    }

    /** Prefer complete sentences, then clauses. Never strand a closing quote or a short tail. */
    static int boundary(String t,int pos){
        if(t.length()-pos<=128)return t.length();
        int best=-1,score=Integer.MIN_VALUE;
        for(int i=pos+38;i<=pos+127;i++){
            if(t.charAt(i)!=' ')continue;
            int k=i-1;
            while(k>pos&&"»”)]".indexOf(t.charAt(k))>=0)k--;
            char c=t.charAt(k);
            int quality=".!?…".indexOf(c)>=0?95:";:".indexOf(c)>=0?70:",–".indexOf(c)>=0?54:0;
            if(t.startsWith(" e ",i)||t.startsWith(" ma ",i)||t.startsWith(" perché ",i))quality+=15;
            if(t.length()-i<22)quality-=70;
            if("«“-".indexOf(c)>=0)quality-=120;
            int value=quality-Math.abs(99-(i-pos))/2;
            if(value>score){best=i+1;score=value;}
        }
        if(best<0)throw new IllegalArgumentException("Nessuna pausa disponibile");
        return best;
    }
}
