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
        voices=list(Path('source/voci').glob('*'))
        assert len([p for p in voices if p.suffix=='.wav'])==10
        assert len([p for p in voices if p.suffix=='.onnx'])==4
        italian=list(Path('source/italiano').glob('*'))
        assert {p.stem for p in italian if p.suffix=='.wav'}=={'Nicola','Sara','Giovanni','Anna'}
        assert len([p for p in italian if p.suffix=='.onnx'])==5
        assert {p.stem for p in italian if p.suffix=='.bin'}=={'segments','im_nicola','if_sara','anna','giovanni'}
        for path in voices+italian:
            name='assets/'+path.relative_to('source').as_posix()
            with apk.open(name) as packed,path.open('rb') as original:
                while True:
                    chunk=original.read(1048576)
                    assert packed.read(1048576)==chunk
                    if not chunk:break
            if path.suffix in ('.wav','.onnx','.bin'):
                assert apk.getinfo(name).compress_type==zipfile.ZIP_STORED
        for abi in ('arm64-v8a','armeabi-v7a','x86','x86_64'):
            assert 'lib/'+abi+'/libonnxruntime.so' in apk.namelist()
print('OK - 73 libri, due forme di Ester, 1338 capitoli, 35727 righe incluse le introduzioni.')
