import json, pymupdf as fitz
from pathlib import Path
doc=fitz.open('source/Bibbia_CEI_2008.pdf')
pages=[]
for p in doc:
    page=[]
    for b in p.get_text('dict',flags=fitz.TEXTFLAGS_DICT & ~fitz.TEXT_PRESERVE_IMAGES)['blocks']:
        for line in b['lines']:
            for s in line['spans']:
                text=s['text'].strip()
                if text:
                    x,y=s['origin']
                    page.append((round(x,1),round(y,1),round(s['size'],1),round(s['bbox'][2],1),
                                 s['text']!=s['text'].rstrip(),s['text']!=s['text'].lstrip(),text))
    pages.append(page)
Path('tmp').mkdir(exist_ok=True)
Path('tmp/pages.json').write_text(json.dumps(pages,ensure_ascii=False),encoding='utf8')
