package it.giuseppe.bibbia;

import ai.onnxruntime.*;
import android.content.res.*;
import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/** Local inference for Supertone Supertonic 3, sherpa-onnx int8 weights.
 * The four ONNX graphs and binary style tables are read from the APK. */
final class Supertonic implements AutoCloseable {
    private static final int SR=44100, STEPS=8;
    private final OrtEnvironment env=OrtEnvironment.getEnvironment();
    private final AssetManager assets;
    private final ArrayList<OrtSession> graphs=new ArrayList<>();
    private final IntBuffer index;
    private final FloatBuffer styles;

    Supertonic(AssetManager assets) throws Exception {
        this.assets=assets;
        index=asset("unicode_indexer.bin").asIntBuffer();
        styles=asset("voice.bin").asFloatBuffer();
        try(OrtSession.SessionOptions options=new OrtSession.SessionOptions()){
            options.setIntraOpNumThreads(3);
            options.setInterOpNumThreads(1);
            options.setMemoryPatternOptimization(false);
            options.setCPUArenaAllocator(false);
            for(String graph:new String[]{"duration_predictor","text_encoder","vector_estimator","vocoder"}){
                graphs.add(env.createSession(asset(graph+".int8.onnx"),options));
            }
        }catch(Exception e){close();throw e;}
    }
    private ByteBuffer asset(String name)throws IOException{
        try(AssetFileDescriptor fd=assets.openFd("voci/"+name);
            FileInputStream stream=new FileInputStream(fd.getFileDescriptor())){
            return stream.getChannel().map(FileChannel.MapMode.READ_ONLY,fd.getStartOffset(),fd.getLength())
                    .order(ByteOrder.LITTLE_ENDIAN);
        }
    }
    public void close(){
        for(OrtSession g:graphs)try{g.close();}catch(OrtException ignored){}
        graphs.clear();
    }
    private OnnxTensor floats(float[] a,long... shape)throws OrtException{
        return OnnxTensor.createTensor(env,FloatBuffer.wrap(a),shape);
    }
    private float[] table(int start,int count){
        float[] a=new float[count];styles.position(start);styles.get(a);return a;
    }
    private float[] ones(int n){
        float[] m=new float[n];Arrays.fill(m,1f);return m;
    }
    private OrtSession.Result run(int graph,Object... pairs)throws OrtException{
        HashMap<String,OnnxTensor> in=new HashMap<>();
        for(int i=0;i<pairs.length;i+=2)in.put((String)pairs[i],(OnnxTensor)pairs[i+1]);
        return graphs.get(graph).run(in);
    }
    private float[] values(OrtSession.Result result){
        FloatBuffer f=((OnnxTensor)result.get(0)).getFloatBuffer();
        float[] a=new float[f.remaining()];f.get(a);return a;
    }
    private long[] encode(String text){
        String line=Normalizer.normalize(text,Normalizer.Form.NFKD).replace('’','\'')
                .replace('–',',').replaceAll("[«»“”\\[\\]]","").trim();
        if(!line.matches(".*[.!?…;:]$"))line+=".";
        String t="<it>"+line+"</it>";
        long[] codes=new long[t.length()];
        for(int i=0;i<t.length();i++){
            int code=index.get(t.charAt(i));
            codes[i]=code<0?index.get(' '):code;
        }
        return codes;
    }
    void render(String text,int voice,File target,BooleanSupplier cancelled)throws Exception{
        long[] codes=encode(text);
        // voice.bin has a 48-byte dimensions header followed by 10 timbre and 10 timing matrices.
        try(OnnxTensor tokens=OnnxTensor.createTensor(env,LongBuffer.wrap(codes),new long[]{1,codes.length});
            OnnxTensor mask=floats(ones(codes.length),1,1,codes.length);
            OnnxTensor timing=floats(table(12+128000+128*voice,128),1,8,16);
            OnnxTensor timbre=floats(table(12+12800*voice,12800),1,50,256);
            OrtSession.Result duration=run(0,"text_ids",tokens,"text_mask",mask,"style_dp",timing);
            OrtSession.Result features=run(1,"text_ids",tokens,"text_mask",mask,"style_ttl",timbre)){
            float seconds=values(duration)[0]/.89f;
            if(!(seconds>0&&seconds<36))throw new IOException("Durata vocale non valida");
            int samples=Math.round(SR*seconds), frames=(samples+3071)/3072;
            float[] z=new float[144*frames];
            Random random=new Random(31L*text.hashCode()+voice);
            for(int j=0;j<z.length;j++)z[j]=(float)random.nextGaussian();
            try(OnnxTensor active=floats(ones(frames),1,1,frames);
                OnnxTensor total=floats(new float[]{STEPS},1)){
                for(int step=0;step<STEPS;step++){
                    if(cancelled.getAsBoolean())throw new CancellationException();
                    try(OnnxTensor noise=floats(z,1,144,frames);
                        OnnxTensor at=floats(new float[]{step},1);
                        OrtSession.Result predicted=run(2,"text_emb",features.get(0),"style_ttl",timbre,
                                "noisy_latent",noise,"latent_mask",active,"text_mask",mask,"current_step",at,"total_step",total)){
                        z=values(predicted);
                    }
                }
            }
            if(cancelled.getAsBoolean())throw new CancellationException();
            try(OnnxTensor latents=floats(z,1,144,frames);
                OrtSession.Result sound=run(3,"latent",latents)){
                writeWave(target,values(sound),samples);
            }
        }
    }
    private void writeWave(File file,float[] audio,int samples)throws IOException{
        int len=Math.min(audio.length,samples);
        float peak=0;
        for(int i=0;i<len;i++)peak=Math.max(peak,Math.abs(audio[i]));
        if(!Float.isFinite(peak)||peak<.0001f)throw new IOException("Segnale audio non valido");
        ByteBuffer b=ByteBuffer.allocate(44+len*2).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x46464952).putInt(36+len*2).putInt(0x45564157).putInt(0x20746d66)
         .putInt(16).putShort((short)1).putShort((short)1).putInt(SR).putInt(SR*2)
         .putShort((short)2).putShort((short)16).putInt(0x61746164).putInt(len*2);
        for(int i=0;i<len;i++)b.putShort((short)Math.round(audio[i]*28500/peak));
        try(FileOutputStream out=new FileOutputStream(file)){out.write(b.array());}
    }
}
