package it.giuseppe.bibbia;

import ai.onnxruntime.*;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/** CPU-only inference shared by the Android reader and the desktop preview builder. */
final class ItalianVoice implements AutoCloseable {
    interface Source { ByteBuffer open(String name) throws IOException; }
    static final int FIRST=10, POCKET=12, VERSES=35727;
    static final String[] NAMES={"Nicola","Sara","Giovanni","Anna"};
    private final OrtEnvironment env=OrtEnvironment.getEnvironment();
    private final ArrayList<OrtSession> graphs=new ArrayList<>();
    private final Source source;
    final boolean pocket;
    private final ByteBuffer segments;
    private final Map<String,OnnxTensor> state=new HashMap<>();
    private final Map<String,OnnxTensor> pinned=new HashMap<>();
    private final Map<String,ByteBuffer> storage=new HashMap<>();
    private static final Set<String> OUTPUTS=new LinkedHashSet<>(Arrays.asList("conditioning","eos_logit"));
    private static final int CAPACITY=1000;

    ItalianVoice(Source src,boolean pocket)throws Exception{
        this.source=src;this.pocket=pocket;
        segments=src.open("segments.bin").order(ByteOrder.LITTLE_ENDIAN);
        String[] files=pocket?new String[]{"text_conditioner","flow_lm_main_int8","flow_lm_flow","mimi_decoder"}
                :new String[]{"model_quantized"};
        try(OrtSession.SessionOptions options=new OrtSession.SessionOptions()){
            options.setIntraOpNumThreads(3);
            options.setInterOpNumThreads(1);
            options.setMemoryPatternOptimization(!pocket);
            options.setCPUArenaAllocator(!pocket);
            for(String file:files)graphs.add(env.createSession(src.open(file+".onnx"),options));
            if(pocket)allocateState();
        }catch(Exception|Error e){close();throw e;}
    }
    public void close(){
        for(OnnxTensor t:state.values())t.close();
        state.clear();storage.clear();pinned.clear();
        for(OrtSession g:graphs)try{g.close();}catch(OrtException ignored){}
        graphs.clear();
    }
    private long[] tokens(int verse,int offset)throws IOException{
        int base=(VERSES+3)*4;
        int pos=base+segments.getInt(verse*4),limit=base+segments.getInt(verse*4+4);
        while(pos<limit){
            int start=segments.getInt(pos),k=segments.getShort(pos+4)&65535,p=segments.getShort(pos+6)&65535;
            pos+=8;
            if(start==offset){
                long[] ids=new long[pocket?p:k+2];
                if(pocket)for(int j=0;j<p;j++)ids[j]=segments.getShort(pos+k+2*j)&65535;
                else for(int j=0;j<k;j++)ids[j+1]=segments.get(pos+j)&255;
                return ids;
            }
            pos+=k+2*p;
        }
        throw new IOException("Indice di pronuncia non valido");
    }
    float[] render(int voice,int verse,int offset,BooleanSupplier cancelled)throws Exception{
        long[] ids=tokens(verse,offset);
        try(OnnxTensor input=OnnxTensor.createTensor(env,LongBuffer.wrap(ids),new long[]{1,ids.length})){
            if(!pocket)return kokoro(voice,input,ids.length-2);
            return narrate(voice,input,Arrays.hashCode(ids),cancelled);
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
            try(OrtSession.Result result=graphs.get(0).run(args)){
                return values(result.get(0));
            }
        }
    }
    // The exported transformer scatters new keys and values into the same buffers.
    // Pinning the outputs avoids copying the entire history for every 80 ms frame.
    private void allocateState()throws OrtException{
        for(int i=0;i<72;i++){
            boolean offset=i%3==2;
            ByteBuffer data=ByteBuffer.allocateDirect(offset?8:CAPACITY*2048).order(ByteOrder.nativeOrder());
            OnnxTensor tensor=offset?OnnxTensor.createTensor(env,data.asLongBuffer(),new long[]{1}):
                    OnnxTensor.createTensor(env,data,new long[]{1,CAPACITY,16,64},OnnxJavaType.FLOAT16);
            storage.put("state_"+i,data);
            state.put("state_"+i,tensor);
            pinned.put("out_state_"+i,tensor);
        }
    }
    private int resetState(int voice)throws IOException{
        ByteBuffer data=source.open(voice==POCKET?"giovanni.bin":"anna.bin").order(ByteOrder.LITTLE_ENDIAN);
        int size=data.getInt();
        for(int i=0;i<72;i++){
            ByteBuffer target=storage.get("state_"+i);
            if(i%3==2){target.putLong(0,size);continue;}
            data.limit(data.position()+size*2048);
            target.clear();target.put(data);target.clear();
            data.limit(data.capacity());
        }
        return size;
    }
    private float[] narrate(int voice,OnnxTensor input,int seed,BooleanSupplier cancelled)throws Exception{
        int used=resetState(voice);
        Map<String,OnnxTensor> args=new HashMap<>(state);
        try(OrtSession.Result text=graphs.get(0).run(Collections.singletonMap("token_ids",input));
            OnnxTensor empty=floats(new float[0],1,0,32)){
            OnnxTensor encoded=(OnnxTensor)text.get(0);
            args.put("sequence",empty);args.put("text_embeddings",encoded);
            try(OrtSession.Result ignored=graphs.get(1).run(args,OUTPUTS,pinned)){
                used+=encoded.getInfo().getShape()[1];
            }
        }
        Random random=new Random(31L*seed+voice);
        float[] frame=new float[32];Arrays.fill(frame,Float.NaN);
        int cap=Math.min(300,CAPACITY-used-1);
        float[] latents=new float[cap*32];
        int end=-1,count=0;
        try(OnnxTensor empty=floats(new float[0],1,0,1024)){
            args.put("text_embeddings",empty);
            while(count<cap){
                if(cancelled.getAsBoolean())throw new CancellationException();
                try(OnnxTensor sequence=floats(frame,1,1,32)){
                    args.put("sequence",sequence);
                    try(OrtSession.Result out=graphs.get(1).run(args,OUTPUTS,pinned)){
                        float score=values(out.get("eos_logit").get())[0];
                        if(count>=6&&score>-4&&end<0)end=count+4;
                        if(end>=0&&count>=end)break;
                        for(int i=0;i<32;i++)frame[i]=(float)(random.nextGaussian()*.6);
                        flow((OnnxTensor)out.get("conditioning").get(),frame);
                    }
                }
                System.arraycopy(frame,0,latents,count*32,32);count++;
            }
        }
        if(end<0)throw new IOException("Frase troppo lunga per la sintesi");
        return decode(latents,count,cancelled);
    }
    private void flow(OnnxTensor condition,float[] frame)throws OrtException{
        Map<String,OnnxTensor> args=new HashMap<>();args.put("c",condition);
        for(int j=0;j<3;j++){
            try(OnnxTensor s=floats(new float[]{j/3f},1,1);
                OnnxTensor t=floats(new float[]{(j+1)/3f},1,1);
                OnnxTensor x=floats(frame,1,32)){
                args.put("s",s);args.put("t",t);args.put("x",x);
                try(OrtSession.Result out=graphs.get(2).run(args)){
                    float[] dir=values(out.get(0));
                    for(int i=0;i<32;i++)frame[i]+=dir[i]/3;
                }
            }
        }
    }
    private float[] decode(float[] latent,int count,BooleanSupplier cancelled)throws Exception{
        OrtSession decoder=graphs.get(3);
        Map<String,OnnxTensor> args=new HashMap<>();
        List<OnnxTensor> initial=new ArrayList<>();
        OrtSession.Result previous=null;
        float[] audio=new float[1920*count];
        try{
            for(Map.Entry<String,NodeInfo> entry:decoder.getInputInfo().entrySet()){
                if(!entry.getKey().startsWith("state_"))continue;
                TensorInfo info=(TensorInfo)entry.getValue().getInfo();
                int bytes=(int)info.getNumElements()*info.type.size;
                ByteBuffer buf=ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
                if(info.type==OnnxJavaType.BOOL)buf.put(0,(byte)1);
                OnnxTensor zero=OnnxTensor.createTensor(env,buf,info.getShape(),info.type);
                initial.add(zero);args.put(entry.getKey(),zero);
            }
            for(int start=0;start<count;start+=8){
                if(cancelled.getAsBoolean())throw new CancellationException();
                int n=Math.min(8,count-start);
                try(OnnxTensor chunk=floats(Arrays.copyOfRange(latent,start*32,(start+n)*32),1,n,32)){
                    args.put("latent",chunk);
                    OrtSession.Result out=decoder.run(args);
                    if(previous!=null)previous.close();
                    previous=out;
                    float[] samples=values(out.get(0));
                    System.arraycopy(samples,0,audio,start*1920,samples.length);
                    for(int i=0;i<initial.size();i++)args.put("state_"+i,(OnnxTensor)out.get("out_state_"+i).get());
                }
            }
            return audio;
        }finally{
            if(previous!=null)previous.close();
            for(OnnxTensor t:initial)t.close();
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
