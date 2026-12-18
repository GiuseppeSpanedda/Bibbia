"""Generate 10 offline listening examples with Supertonic 3 and ONNX Runtime."""
from pathlib import Path
import math,unicodedata,wave
import numpy as np
import onnxruntime as rt

d=Path('source/voci')
dest=Path("tmp/provini")
dest.mkdir(exist_ok=True)
opt=rt.SessionOptions()
opt.intra_op_num_threads=4
def load(name):
    return rt.InferenceSession(str(d/(name+'.int8.onnx')),opt,providers=['CPUExecutionProvider'])
duration,encoder,estimator,vocoder=map(load,['duration_predictor','text_encoder','vector_estimator','vocoder'])
index=np.fromfile(d/'unicode_indexer.bin','<i4')
voices=np.fromfile(d/'voice.bin','<f4',offset=48)
tone=voices[:128000].reshape(10,50,256)
timing=voices[128000:].reshape(10,8,16)
sr=44100
rng=np.random.default_rng(23)
def synth(text,k,speed=.89,steps=9):
    chars='<it>'+unicodedata.normalize("NFKD",text)+'</it>'
    ids=np.array([[index[ord(ch)] for ch in chars]],dtype=np.int64)
    assert ids.min()>=0
    mask=np.ones((1,1,len(chars)),np.float32)
    inputs=dict(text_ids=ids,text_mask=mask)
    seconds=duration.run(None,dict(inputs,style_dp=timing[k:k+1]))[0].item()/speed
    assert 1<seconds<16, seconds
    voice=tone[k:k+1]
    encoded=encoder.run(None,dict(inputs,style_ttl=voice))[0]
    n=math.ceil(seconds*sr/3072)
    latent=rng.standard_normal((1,144,n),dtype=np.float32)
    cond=dict(text_emb=encoded,style_ttl=voice,latent_mask=np.ones((1,1,n),np.float32),
              text_mask=mask,total_step=np.array([steps],np.float32))
    for j in range(steps):
        latent=estimator.run(None,dict(cond,noisy_latent=latent,current_step=np.array([j],np.float32)))[0]
    return vocoder.run(None,dict(latent=latent))[0].reshape(-1)[:round(seconds*sr)]
lines=[r.split('\t')[-1] for r in Path('app/src/main/assets/verses.tsv').read_text(encoding='utf8').splitlines() if r.startswith(('Salmi\t23\t1\t','Salmi\t23\t2\t'))]
lines[0]=lines[0].split('. ',2)[2]
for k in range(10):
    audio=np.concatenate([synth(lines[0],k),np.zeros(round(sr*.55)),synth(lines[1],k)])
    peak=np.max(abs(audio))
    assert np.isfinite(peak) and peak>.01
    print(k+1,round(len(audio)/sr,2),round(peak,3),flush=True)
    with wave.open(str(dest/('Voce-%02d.wav'%(k+1))),'wb') as f:
        f.setparams((1,2,sr,0,'NONE','not compressed'))
        f.writeframes(np.round(audio*28500/peak).astype('<i2').tobytes())
