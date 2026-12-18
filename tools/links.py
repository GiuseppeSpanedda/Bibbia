"""Create lexical cross-references. These are similarities, not theological citations."""
from collections import Counter, defaultdict
from pathlib import Path
import math, re, struct, unicodedata

rows=[line.split('\t') for line in Path('app/src/main/assets/verses.tsv').read_text(encoding="utf-8").splitlines()]
assert len(rows)==35727
def words(text):
    text=unicodedata.normalize("NFD",text.casefold())
    return set(re.findall(r"[a-z]{4,}","".join(c for c in text if not unicodedata.combining(c))))

terms=[words(row[-1]) for row in rows]
freq=Counter(word for bag in terms for word in bag)
index=defaultdict(list)
for i,bag in enumerate(terms):
    for word in bag:
        if 2<=freq[word]<=350:index[word].append(i)
idf={word:math.log(len(rows)/len(hits))**2 for word,hits in index.items()}
links=[]
for i,bag in enumerate(terms):
    score=defaultdict(float)
    for word in sorted(bag & idf.keys()):
        for j in index[word]:
            if abs(i-j)>2 and rows[i][-1]!=rows[j][-1]:score[j]+=idf[word]
    best=-1
    high=0
    for j,value in score.items():
        if value<75:continue
        common=bag & terms[j]
        if len(common & idf.keys())<2:continue
        rank=value*(1+0.12*len(common))/math.sqrt(6+len(terms[j]))
        if rank>high:best,high=j,rank
    links.append(best)
Path("app/src/main/assets/rimandi.bin").write_bytes(struct.pack("<35727i",*links))
print(sum(x>=0 for x in links),"rimandi lessicali")
