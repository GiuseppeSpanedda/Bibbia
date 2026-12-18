package it.giuseppe.bibbia;

import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.util.Arrays;

public class VoiceDemo {
    static final File base=new File("source/italiano");
    static ByteBuffer open(String name)throws IOException{
        try(FileInputStream in=new FileInputStream(new File(base,name))){
            return in.getChannel().map(FileChannel.MapMode.READ_ONLY,0,in.getChannel().size());
        }
    }
    public static void main(String[] args)throws Exception{
        for(int bank=10;bank<14;bank+=2){
            try(ItalianVoice model=new ItalianVoice(VoiceDemo::open,bank==12)){
                for(int v=bank;v<bank+2;v++){
                    String name=ItalianVoice.NAMES[v-10];
                    long start=System.nanoTime();
                    float[] a=model.render(v,ItalianVoice.VERSES,0,()->false);
                    float[] b=model.render(v,ItalianVoice.VERSES+1,0,()->false);
                    float[] combined=Arrays.copyOf(a,a.length+13200+b.length);
                    System.arraycopy(b,0,combined,a.length+13200,b.length);
                    ItalianVoice.wave(new File(base,name+".wav"),combined);
                    System.out.printf("%s %.1f s di audio in %.1f s%n",name,combined.length/24000.,(System.nanoTime()-start)/1e9);
                    for(String arg:args){
                        int n=Integer.parseInt(arg);
                        ItalianVoice.wave(new File("tmp/mobile/"+name+n+".wav"),model.render(v,n,0,()->false));
                    }
                }
            }
        }
    }
}
