package it.giuseppe.bibbia;

import ai.onnxruntime.*;
import java.io.*;
import java.nio.*;
import java.util.*;
/** CPU-only inference shared by the Android reader and the desktop preview builder. */
final class ItalianVoice implements AutoCloseable {
    interface Source { ByteBuffer open(String name) throws IOException; }
    static final int FIRST=10, VERSES=35727;
    static final String[] NAMES={"Nicola","Sara"};
    private final OrtEnvironment env=OrtEnvironment.getEnvironment();
    private final OrtSession graph;
    private final Source source;
    private final ByteBuffer segments;

    ItalianVoice(Source src)throws Exception{
        source=src;
        segments=src.open("segments.bin").order(ByteOrder.LITTLE_ENDIAN);
        try(OrtSession.SessionOptions options=new OrtSession.SessionOptions()){
            options.setIntraOpNumThreads(3);
            options.setInterOpNumThreads(1);
            graph=env.createSession(src.open("model_quantized.onnx"),options);
        }
    }
    public void close(){
        try{graph.close();}catch(OrtException ignored){}
    }
    private long[] tokens(int verse,int offset)throws IOException{
        int base=(VERSES+3)*4;
        int pos=base+segments.getInt(verse*4),limit=base+segments.getInt(verse*4+4);
        while(pos<limit){
            int start=segments.getInt(pos),k=segments.getShort(pos+4)&65535;
            pos+=6;
            if(start==offset){
                long[] ids=new long[k+2];
                for(int j=0;j<k;j++)ids[j+1]=segments.get(pos+j)&255;
                return ids;
            }
            pos+=k;
        }
        throw new IOException("Indice di pronuncia non valido");
    }
    float[] render(int voice,int verse,int offset)throws Exception{
        long[] ids=tokens(verse,offset);
        try(OnnxTensor input=OnnxTensor.createTensor(env,LongBuffer.wrap(ids),new long[]{1,ids.length})){
            return kokoro(voice,input,ids.length-2);
        }
    }
    private OnnxTensor floats(float[] a,long... shape)throws OrtException{
        return OnnxTensor.createTensor(env,FloatBuffer.wrap(a),shape);
    }
    private static float[] values(OnnxValue v){
        FloatBuffer f=((OnnxTensor)v).getFloatBuffer();
        float[] a=new float[f.remaining()];f.get(a);return a;
    }
    private float[] kokoro(int voice,OnnxTensor input,int len)throws Exception{
        FloatBuffer table=source.open(voice==FIRST?"im_nicola.bin":"if_sara.bin")
                .order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer();
        float[] style=new float[256];
        table.position(256*len);table.get(style);
        try(OnnxTensor tone=floats(style,1,256);
            OnnxTensor speed=floats(new float[]{voice==FIRST?.78f:.75f},1)){
            Map<String,OnnxTensor> args=new HashMap<>();
            args.put("input_ids",input);args.put("style",tone);args.put("speed",speed);
            try(OrtSession.Result result=graph.run(args)){
                return values(result.get(0));
            }
        }
    }
    static void wave(File target,float[] audio)throws IOException{
        float peak=0;
        for(float x:audio)peak=Math.max(peak,Math.abs(x));
        if(!Float.isFinite(peak)||peak<.0001f)throw new IOException("Segnale audio non valido");
        int bytes=audio.length*2;
        ByteBuffer b=ByteBuffer.allocate(44+bytes).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x46464952).putInt(36+bytes).putInt(0x45564157).putInt(0x20746d66)
         .putInt(16).putShort((short)1).putShort((short)1).putInt(24000).putInt(48000)
         .putShort((short)2).putShort((short)16).putInt(0x61746164).putInt(bytes);
        for(float x:audio)b.putShort((short)Math.round(x*28500/peak));
        try(FileOutputStream file=new FileOutputStream(target)){file.write(b.array());}
    }
}
