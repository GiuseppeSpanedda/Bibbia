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
        assert sum(n.startswith('assets/') and n.endswith('.ogg') for n in names)==14
        assert [n for n in names if n.endswith('.onnx')]==['assets/italiano/model_quantized.onnx']
        assert {n for n in names if n.endswith('.bin') and n.startswith('assets/')}=={
            'assets/italiano/'+n+'.bin' for n in ('segments','im_nicola','if_sara')}
        base=Path('source/light')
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
        for pack,folder in [('Classiche','voci'),('Giovanni-Anna','italiano')]:
            metadata=apk.read('assets/'+pack+'.properties').decode('ascii')
            info=dict(row.split('=') for row in metadata.splitlines())
            with (Path('Consegna/Pacchetti')/(pack+'.bin')).open('rb') as f:
                assert f.seek(0,2)==int(info.pop('bytes'))
                f.seek(0)
                assert hashlib.file_digest(f,'sha256').hexdigest()==info.pop('sha256')
                for part,entry in info.items():
                    pos,size=map(int,entry.split(','))
                    original=Path('source')/folder/part
                    assert pos%16384==0 and original.stat().st_size==size
                    f.seek(pos)
                    with original.open('rb') as source:
                        while block:=source.read(1048576):
                            assert f.read(len(block))==block
            print('OK - '+pack)
print('OK - 73 libri, due forme di Ester, 1338 capitoli, 35727 righe incluse le introduzioni.')
