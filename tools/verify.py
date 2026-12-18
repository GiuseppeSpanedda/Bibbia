"""Run from the root with Python 3.10+ and optionally pass an APK."""
from pathlib import Path
import hashlib,sys,zipfile
from collections import defaultdict

src=Path('source/Bibbia_CEI_2008.pdf').read_bytes()
assert hashlib.sha256(src).hexdigest()=='d1ce24279cbc0a512a2efcf73e649ffd60fefb14672f92d0601c03dfb4583f0d'
data=Path('app/src/main/assets/verses.tsv').read_bytes()
refs={}
books=defaultdict(set)
previous=0
for line in data.decode().splitlines():
    b,c,n,p,t=line.split('\t')
    key=b,c,n
    assert key not in refs and t.strip()
    assert previous<=int(p)<=1714
    previous=int(p)
    assert all(s not in t for s in ['Bibbia CEI','Preghiamo.org','NVg','\ufffd'])
    refs[key]=t
    if c.isdigit(): books[b].add(int(c))
assert len(refs)==35727 and len(books)==74
assert list(books)[47]=='Matteo'
assert sum(map(len,books.values()))==1338
assert all(cs==set(range(1,max(cs)+1)) for cs in books.values())
assert sum(t=='—' for t in refs.values())==16
# Full reference transcription, including whitespace and page breaks.
assert hashlib.sha256(data).hexdigest()=='0fd7e1fb354175eb4ecb8a9046e213e43656714b291edaade647a09e808b3b23'
assert len([k for k in refs if k[:2]==('Salmi','119')])==176
if len(sys.argv)>1:
    with zipfile.ZipFile(sys.argv[1]) as apk:
        assert apk.testzip() is None
        assert apk.read('assets/verses.tsv')==data
        assert apk.read('assets/Bibbia_CEI_2008.pdf')==src
        names=apk.namelist()
        assert sum(n.endswith('/libonnxruntime.so') for n in names)==1
        base=Path('source/four')
        assert {n for n in names if n.startswith('assets/')} == {
            'assets/'+p.relative_to(base).as_posix() for p in base.rglob('*') if p.is_file()
        } | {'assets/verses.tsv','assets/letture.txt','assets/libri.txt','assets/rimandi.bin',
             'assets/LICENSE-Qwen.txt','assets/LICENSE-llama.txt'}
        abi=next(n.split('/')[1] for n in names if n.endswith('/libonnxruntime.so'))
        assert ('lib/'+abi+'/libstudy.so' in names)==(abi in ('arm64-v8a','x86_64'))
        assert not any(n.endswith('.gguf') for n in names)
        for asset in ('letture.txt','libri.txt','rimandi.bin','LICENSE-Qwen.txt','LICENSE-llama.txt'):
            assert apk.read('assets/'+asset)==(Path('app/src/main/assets')/asset).read_bytes()
        assert {n for n in names if n.endswith('.ogg')}=={
            'assets/italiano/Nicola.ogg','assets/italiano/Sara.ogg',
            'assets/voci/Voce-05.ogg','assets/voci/Voce-10.ogg'}
        assert {n for n in names if n.endswith('.onnx')}=={
            'assets/italiano/model_quantized.onnx',
            *('assets/voci/'+name+'.int8.onnx' for name in
              ('duration_predictor','text_encoder','vector_estimator','vocoder'))}
        assert {n for n in names if n.endswith('.bin') and n.startswith('assets/')}=={
            'assets/rimandi.bin','assets/italiano/segments.bin','assets/italiano/im_nicola.bin','assets/italiano/if_sara.bin',
            'assets/voci/unicode_indexer.bin','assets/voci/Voce-05.bin','assets/voci/Voce-10.bin'}
        source=Path('source/voci/voice.bin').read_bytes()[48:]
        for num in (5,10):
            profile=apk.read(f'assets/voci/Voce-{num:02}.bin')
            assert profile[:51200]==source[(num-1)*51200:num*51200]
            assert profile[51200:]==source[512000+(num-1)*512:512000+num*512]
        for path in base.rglob('*'):
            if not path.is_file():continue
            name='assets/'+path.relative_to(base).as_posix()
            with apk.open(name) as packed,path.open('rb') as original:
                while True:
                    chunk=original.read(1048576)
                    assert packed.read(1048576)==chunk
                    if not chunk:break
            if path.suffix in ('.ogg','.onnx','.bin'):
                assert apk.getinfo(name).compress_type==zipfile.ZIP_STORED
        print('OK - Nicola, Sara, Voce 5 e Voce 10 incluse.')
print('OK - 73 libri, due forme di Ester, 1338 capitoli, 35727 righe incluse le introduzioni.')
