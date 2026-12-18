"""Convert spans from the supplied CEI 2008 edition to one row per verse."""
import re, json, collections
from pathlib import Path
pages=json.loads(Path('tmp/pages.json').read_text(encoding='utf8'))
assert len(pages)==1715
rows=[]
chapters=collections.defaultdict(list)
previous=None
acrostic=set('Alef Bet Ghimel Dalet He Vau Zain Het Tet Iod Caf Lamed Mem Nun Samec Ain Pe Sade Kof Res Sin Tau'.split())
def verse(n):
    global previous
    previous=None
    rows.append([book,ch,n,page,''])

def append(s,t):
    global previous
    x,y,_,_,_,leading,_=s
    sep=' '
    if previous:
        _,py,_,end,trail,_,_=previous
        if abs(py-y)<1 and not (trail or leading) and -2<x-end<1.6:
            sep=''
    if rows[-1][-1].endswith(('’', "'", '«','-', '(')) or t.startswith(('.',',','!',':',';',')','?','»','’')):
        sep=''
    rows[-1][-1]=(rows[-1][-1]+sep+t).strip()
    previous=s

# Glyphs in the source that look like numbers but are letters in context.
letters={931:{'0 figlie':'o figlie','1 figli':'I figli'},936:{'10 venni':'Io venni','11':'Il'},
         1216:{'0':'o','1':'I'},1367:{'10 risposi':'Io risposi','11 Signore':'Il Signore'},
         1383:{'0 mia':'o mia','1 miei':'I miei'},1660:{'10 sarò':'Io sarò','11 tuo':'Il tuo'}}
for page,spans in enumerate(pages,1):
    if len(spans)<=2: continue
    name=spans[0][-1]
    if name!='Ester': book=name
    if page==555: book='Ester (greco)'
    start={522:18,555:52,966:60}.get(page,17 if spans[1][-1]=='L' else 1)
    body=list(enumerate(spans[start:None if page in (848,986) else -2],start))
    if page in (693,694,726,834,835,836,848,875,876):
        body.sort(key=lambda pair:pair[1][1])
    for j,s in body:
        x,y,size,end,trail,leading,t=s
        key=page,j
        if key==(992,13): continue
        if key==(992,14): t=t[:-1]
        if key==(992,26): t=t[1:-1]
        if key in {(562,8),(562,33),(562,40),(565,78),(971,9),(983,38),(986,36),(990,49)}: continue
        if key in {(561,13),(561,44),(565,56)}: t=t[1:]
        t={(561,12):'17h',(561,43):'17o',(561,72):'17v',(565,55):'12o',(980,42):'19'}.get(key,t)
        if 966<=page<=1047 or 555<=page<=568:
            if t in ('r','^'): continue
            t=t.replace('^','')
        # Verse starts whose superscript is absent in the PDF text layer.
        missing={(986,1):'6',(995,66):'27',(1001,24):'6',(1013,15):'9',(1661,63):'13'}
        if key in missing: verse(missing[key])
        if t=='Testo ebraico':
            book='Ester (ebraico)'
            continue
        if t=='Prologo*':
            ch='Prologo'
            verse('–')
            continue
        if key==(1248,48):
            ch='6'
            verse('–')
            t+='.'
        if size>=12 and t.isdigit() and x<110 or t.startswith('Salmo ') and 685<=page<=878:
            ch=re.search(r'\d+',t)[0]
            chapters[book].append(int(ch))
            continue
        if size<=11:
            # Running notes and superscript apparatus are visible in the original PDF.
            if size<=8.6 and size>=7.7 or page==848 and size==9:
                m=re.search(r'\d+[a-z]?',t)
                if m:
                    if t=='25,19':
                        ch='25'
                        verse('19')
                        ch='26'
                    else:
                        verse(m[0])
            continue
        # Acrostic headings in the margin belong to the PDF layout, not the preceding verse.
        if size==11.6 and t in acrostic: continue
        for a,b in letters.get(page,{}).items():
            if t==a or t.startswith(a) and len(a)>2:
                t=b+t[len(a):]
        for piece in re.split(r'(\d+)',t):
            if piece.isdigit(): verse(piece)
            elif piece.strip(): append(s,piece.strip())

for idx,row in enumerate(rows):
    row[-1]=' '.join(row[-1].split())
    if row[-1].endswith('['):
        row[-1]=row[-1][:-1].rstrip()
        rows[idx+1][-1]='['+rows[idx+1][-1]
    if row[-1]=='[]':
        row[2]='['+row[2]+']'
        row[-1]='—'
assert len(set(tuple(r[:3]) for r in rows))==len(rows)
assert all(r[-1] for r in rows)
for b,cs in chapters.items():
    if cs!=list(range(1,cs[-1]+1)): print('chapters',b,cs)
print(len(chapters),sum(map(len,chapters.values())),len(rows))
issues=[]
for j,(b,ch,n,pg,t) in enumerate(rows):
    prev=rows[j-1]
    if not t or n.isdigit() and int(n)!=(int(prev[2])+1 if prev[:2]==[b,ch] and prev[2].isdigit() else 1):
        issues.append(f'{pg} {b} {ch} {prev[2]}->{n}: {t[:35]}')
print(len(issues))
Path('tmp/check.txt').write_text('\n'.join(issues),encoding='utf8')
out=Path('app/src/main/assets')
out.mkdir(parents=True,exist_ok=True)
(out/'verses.tsv').write_text(''.join('\t'.join(map(str,row))+'\n' for row in rows),encoding='utf8',newline='\n')
