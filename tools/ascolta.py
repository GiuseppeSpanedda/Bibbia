from pathlib import Path
import base64,wave
from html import escape

folder=Path('source/voci')
Path('Consegna').mkdir(exist_ok=True)
cards=[]
for i,(path,name,gender) in enumerate([
    (Path("source/italiano/Nicola.wav"),"Nicola","Maschile"),
    (Path("source/italiano/Sara.wav"),"Sara","Femminile"),
    (folder/"Voce-05.wav","Voce 5","Femminile"),
    (folder/"Voce-10.wav","Voce 10","Maschile"),
],1):
    with wave.open(str(path),'rb') as f:
        assert f.getframerate() in (24000,44100) and f.getnchannels()==1
        seconds=round(f.getnframes()/f.getframerate())
    src=base64.b64encode(path.read_bytes()).decode('ascii')
    cards.append(f'''<button onclick="play({i})" id="v{i}" aria-pressed="false"><span class="icon">▶</span>
      <span>{name}<small>{gender} · {seconds} s</small></span></button>
      <audio preload="none" id="s{i}" src="data:audio/wav;base64,{src}" onended="stop()"></audio>''')
html='''<!doctype html><html lang="it"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Salmo 23 · Scegli la tua voce</title>
<style>
*{box-sizing:border-box}body{background:#fffcf5;color:#204e42;margin:0 auto;padding:36px 18px;font:16px system-ui;max-width:740px}
header,footer{text-align:center}header div{font-size:12px;letter-spacing:3px;color:#946422;font-weight:600}
h1{font:normal clamp(31px,5vw,43px) Georgia,serif;margin:14px 0}
blockquote{font:italic 20px/1.5 Georgia,serif;margin:20px auto;color:#433e33;max-width:480px}
section{display:grid;grid-template-columns:repeat(2,1fr);gap:10px;margin:26px 0}
button{color:inherit;display:flex;align-items:center;text-align:left;background:#edf2e8;border:none;border-radius:16px;padding:14px;cursor:pointer;font:600 17px system-ui;gap:12px}
button:hover{background:#dae6d6}button[aria-pressed=true]{background:#185747;color:white}
.icon{display:grid;place-items:center;width:34px;height:34px;border-radius:50%;font-size:14px;background:#fffcf5;color:#185747}
small{display:block;font:normal 13px system-ui;margin-top:3px}footer{font-size:14px;line-height:1.55;color:#5e6359}
@media(max-width:450px){button{padding:10px 6px;gap:6px}small{font-size:11px}.icon{width:26px;height:26px}}
</style>
<header><div>BIBBIA CEI 2008 · SALMO 23</div><h1>Quale voce preferisci?</h1>
<blockquote>«{brano}»</blockquote>
Tocca una voce per ascoltare. Tocca di nuovo per fermarla.</header>
<section>'''+''.join(cards)+'''</section>
<footer>Quattro provini sintetici generati con Kokoro e Supertonic 3.<br>Salmo 23,1-2 · CEI 2008 · Preghiamo.org · Uso personale</footer>
<script>
let current=0
const el=id=>document.getElementById(id)
function stop(){
 if(!current)return
 const player=el('s'+current),btn=el('v'+current)
 player.pause()
 player.currentTime=0
 btn.setAttribute('aria-pressed','false')
 btn.firstElementChild.textContent='▶'
 current=0
}
function play(i){
 const same=current===i
 stop()
 if(same)return
 current=i
 const btn=el('v'+i)
 btn.setAttribute('aria-pressed','true')
 btn.firstElementChild.textContent='Ⅱ'
 el('s'+i).play().catch(()=>{if(current===i)stop()})
}
</script></html>'''
lines=[r.split('\t')[-1] for r in Path('app/src/main/assets/verses.tsv').read_text(encoding='utf8').splitlines() if r.startswith(('Salmi\t23\t1\t','Salmi\t23\t2\t'))]
excerpt=lines[0].split('. ',2)[2]+' '+lines[1]
Path('Consegna/Ascolta-le-4-voci.html').write_text(html.replace('{brano}',escape(excerpt)),encoding='utf8')
