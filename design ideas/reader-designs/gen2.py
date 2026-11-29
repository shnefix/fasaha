import os, re, json
from gen import THEMES, WORDS, PARA, TOPICS, D

T = {t['slug']: t for t in THEMES}

def paras(tag='p', cls=''):
    out = []
    for i, p in enumerate(PARA):
        p = p.replace('<h>', '<mark class="hl">').replace('</h>', '</mark>')
        p = re.sub(r'<w k="(\w+)">([^<]+)</w>', r'<button class="word" data-k="\1" type="button">\2</button>', p)
        out.append(f'<{tag} class="{cls}" data-i="{i}">{p}</{tag}>')
    return out

BASE = '''*{box-sizing:border-box}
html,body{overflow-x:clip}
body{background:var(--bg);color:var(--ink);font-family:var(--f-body);margin:0;line-height:1.5}
.wrap{max-width:1240px;margin:0 auto;padding-block:32px 64px;padding-left:max(16px,env(safe-area-inset-left,0px));padding-right:max(16px,env(safe-area-inset-right,0px))}
h1,h2,h3{font-family:var(--f-disp);font-weight:var(--disp-w);margin:0;text-wrap:balance;overflow-wrap:break-word;min-width:0}
button{font:inherit;cursor:pointer}
button:focus-visible{outline:2px solid var(--focus);outline-offset:2px}
.hl{background:var(--hl);color:var(--onhl);padding:1px 2px;border-radius:3px}
.word{color:inherit;background:none;border:0;padding:0;text-decoration:underline dotted var(--acc);text-decoration-thickness:2px;text-underline-offset:4px}
.word.on{background:var(--acc);color:var(--onacc);border-radius:4px;text-decoration:none;padding:0 3px}
.btn{border:0;border-radius:99px;padding:10px 16px;font-weight:600;background:var(--acc);color:var(--onacc)}
.btn.done{background:var(--ok)}
.ghost{background:transparent;color:inherit;box-shadow:inset 0 0 0 1px currentColor}
.mute{color:var(--mute)}
@media (prefers-reduced-motion:no-preference){.pop{animation:pop .22s ease-out}@keyframes pop{from{opacity:0;transform:translateY(8px)}}}
'''

SHARED_JS = '''<script>
const W=%s;const saved=new Set(['ephemeral','brittle']);
function wordsIn(root,fn){root.querySelectorAll('.word').forEach(b=>b.addEventListener('click',()=>{root.querySelectorAll('.word').forEach(x=>x.classList.toggle('on',x===b));fn(b.dataset.k,b)}))}
function addBtn(btn,k,after){const set=()=>{btn.textContent=saved.has(k)?'Added to Mnemo':'Add to Mnemo';btn.classList.toggle('done',saved.has(k))};set();btn.onclick=()=>{saved.add(k);set();after&&after()}}
function highlightSelection(root){const s=getSelection();if(!s.rangeCount||s.isCollapsed)return false;const r=s.getRangeAt(0);if(!root.contains(r.commonAncestorContainer))return false;const m=document.createElement('mark');m.className='hl';try{r.surroundContents(m)}catch(e){return false}s.removeAllRanges();return true}
</script>''' % json.dumps(WORDS)

def page(t, title, body, css, js):
    return f'''<title>{title}</title>
<meta name="claude:viewport-fit-sides" content="cover">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?{t["fonts"]}&display=swap">
<style>
/* {title}: {t["concept"]} */
:root{{color-scheme:dark;{t["tokens"]}}}
{BASE}
{css}
</style>
{body}
{SHARED_JS}
<script>{js}</script>
'''

# ---------- 1. Nocturne: bookshelf + open book with marginalia ----------
def nocturne():
    t = T['nocturne']
    spines = []
    cols = ['#f3c96a', '#5fa8e8', '#c97b63', '#7ed6a6', '#b39ddb', '#e8e1cf']
    for i, (name, n) in enumerate(TOPICS):
        books = ''.join(f'<span class="spine" style="background:{cols[(i+j)%6]};height:{70+((i*7+j*13)%40)}px"></span>' for j in range(min(n, 7)))
        spines.append(f'<button class="shelf{" on" if i==0 else ""}" type="button"><span class="books">{books}</span><span class="sname">{name}</span><span class="mute">{n} scripts</span></button>')
    ps = ''.join(paras())
    body = f'''<div class="wrap">
<header class="mast"><h1>Nocturne</h1><p class="mute">A night library for scripts you love. Choose a shelf, open a script, and keep notes in the margin.</p></header>
<section class="shelves" aria-label="Topics">{"".join(spines)}</section>
<section class="book">
 <article class="leaf" id="leaf">
  <div class="runhead"><span>The Long Road to Thinking Machines</span><span>Chapter 1, The dream</span></div>
  <h2>The dream</h2>
  {ps}
  <div class="tools"><button class="btn" id="hlbtn" type="button">Highlight selected text</button><span class="mute" id="hlmsg">Select words on the page, then press the button.</span></div>
  <div class="folio">p. 3 of 41</div>
 </article>
 <aside class="margin" aria-label="Margin notes">
  <div class="note pop" id="note"></div>
  <h3>In this margin</h3>
  <ul class="pinned" id="pinned"></ul>
 </aside>
</section>
</div>'''
    css = '''
.mast{display:flex;flex-wrap:wrap;gap:12px 40px;align-items:end;margin-bottom:28px}
.mast h1{font-size:clamp(2.4rem,6vw,4rem);line-height:1}
.mast p{max-width:46ch;margin:0}
.shelves{display:grid;grid-template-columns:repeat(auto-fill,minmax(170px,1fr));gap:18px;margin-bottom:40px}
.shelf{display:grid;gap:4px;text-align:left;background:none;border:0;color:var(--ink);padding:0}
.books{display:flex;align-items:end;gap:3px;height:112px;padding:0 10px;border-bottom:6px solid var(--line)}
.spine{width:16px;border-radius:3px 3px 0 0;opacity:.75}
.shelf.on .spine{opacity:1}
.shelf.on .sname{color:var(--acc)}
.sname{font-family:var(--f-disp);font-size:1.15rem;margin-top:6px}
.book{display:grid;grid-template-columns:minmax(0,1fr) 300px;gap:0;border-radius:6px;overflow:hidden;box-shadow:0 30px 60px rgb(0 0 0 / .4)}
.leaf{background:var(--screen);padding:40px clamp(20px,5vw,64px);font-family:var(--f-read);font-size:1.12rem;line-height:1.8;display:grid;gap:18px;max-width:none}
.leaf p{margin:0;max-width:62ch}
.leaf h2{font-size:2.4rem}
.runhead{display:flex;justify-content:space-between;gap:12px;flex-wrap:wrap;font-family:var(--f-body);font-size:.8rem;color:var(--mute);border-bottom:1px solid var(--line);padding-bottom:10px}
.folio{font-family:var(--f-body);font-size:.8rem;color:var(--mute);text-align:center}
.tools{display:flex;flex-wrap:wrap;gap:12px;align-items:center;font-family:var(--f-body);font-size:.85rem}
.margin{background:var(--card2);padding:32px 24px;display:grid;gap:16px;align-content:start;border-left:1px dashed var(--line)}
.note{background:var(--sheet);color:var(--onsheet);padding:18px;border-radius:4px;transform:rotate(-1.2deg);display:grid;gap:8px;box-shadow:0 10px 24px rgb(0 0 0 / .3)}
.note b{font-family:var(--f-disp);font-size:1.6rem;font-weight:500}
.note p{margin:0;font-size:.92rem}
.note i{font-family:var(--f-read);font-size:.9rem}
.note .btn{background:var(--onsheet);color:var(--sheet);justify-self:start}
.margin h3{font-size:1.1rem}
.pinned{list-style:none;margin:0;padding:0;display:grid;gap:8px;font-size:.9rem}
.pinned li{border-bottom:1px solid var(--line);padding-bottom:8px}
@media (max-width:820px){.book{grid-template-columns:minmax(0,1fr)}.margin{border-left:0;border-top:1px dashed var(--line)}}
'''
    js = '''
const note=document.getElementById('note'),pin=document.getElementById('pinned');
function renderPins(){pin.innerHTML=[...saved].map(k=>`<li><b>${k}</b><br><span class="mute">${W[k]?W[k][2]:'Saved earlier'}</span></li>`).join('')}
function show(k){const w=W[k];note.innerHTML=`<b>${k}</b><span>${w[0]}, ${w[1]}</span><p>${w[2]}</p><i>“${w[3]}”</i><button class="btn" type="button"></button>`;note.classList.remove('pop');void note.offsetWidth;note.classList.add('pop');addBtn(note.querySelector('button'),k,renderPins)}
wordsIn(document.getElementById('leaf'),show);
document.getElementById('hlbtn').onclick=()=>{document.getElementById('hlmsg').textContent=highlightSelection(document.getElementById('leaf'))?'Highlighted.':'Select a few words inside one sentence first.'};
document.querySelectorAll('.shelf').forEach(s=>s.onclick=()=>{document.querySelectorAll('.shelf').forEach(x=>x.classList.toggle('on',x===s))});
document.querySelector('[data-k="humble"]').click();renderPins();
'''
    return page(t, 'Nocturne', body, css, js)

# ---------- 2. Marquee: cinema posters + one-scene-at-a-time screening ----------
def marquee():
    t = T['marquee']
    posters = [('The Long Road to Thinking Machines', 'History of tech', '#e9a33c', '#c0392b'),
               ('How the Internet Was Wired', 'History of tech', '#e0574a', '#f2b33d'),
               ('The Mind That Forgets', 'Psychology', '#f2b33d', '#4a1724'),
               ('Light Years Away', 'Space', '#c0392b', '#fbeee2')]
    ph = ''.join(f'''<button class="poster{' on' if i==0 else ''}" type="button" style="--p1:{a};--p2:{b}"><svg viewBox="0 0 120 150" aria-hidden="true"><rect width="120" height="150" fill="{a}"/><circle cx="{60+i*8}" cy="{55+i*6}" r="{34-i*3}" fill="{b}"/><rect x="0" y="{100+i*4}" width="120" height="60" fill="#2a0c14" opacity=".35"/></svg><b>{n}</b><span>{tp}</span></button>''' for i, (n, tp, a, b) in enumerate(posters))
    scenes = ''.join(paras('p', 'scene'))
    topics = ''.join(f'<li>{n} <span>{c}</span></li>' for n, c in TOPICS)
    body = f'''<div class="lights" aria-hidden="true"></div>
<div class="wrap">
<header class="head"><h1>Marquee</h1><ul class="prog">{topics}</ul></header>
<section><h2 class="sec">Now showing in History of tech</h2><div class="posters">{ph}</div></section>
<section class="theatre">
 <div class="screen" id="screen">{scenes}</div>
 <div class="ctrl"><button class="btn ghost" id="prev" type="button">Previous scene</button><span id="count">Scene 1 of 4</span><button class="btn" id="keep" type="button">Keep this line</button><button class="btn ghost" id="next" type="button">Next scene</button></div>
 <div class="stubs"><div class="stub pop" id="stub"></div><div class="kept"><h3>Lines you kept</h3><ol id="kept"></ol></div></div>
</section>
</div>'''
    css = '''
.lights{height:14px;background:radial-gradient(circle,var(--acc) 3px,transparent 4px) 0 0/22px 14px}
.head{display:flex;flex-wrap:wrap;justify-content:space-between;align-items:end;gap:16px;margin-bottom:32px}
.head h1{font-size:clamp(3rem,9vw,6rem);font-style:italic;line-height:.9;color:var(--acc)}
.prog{list-style:none;padding:0;margin:0;display:flex;flex-wrap:wrap;gap:6px 18px;font-size:.9rem}
.prog span{color:var(--mute)}
.sec{font-size:1.3rem;margin-bottom:14px}
.posters{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:16px;margin-bottom:48px}
.poster{background:var(--card2);border:0;border-radius:6px;padding:0 0 12px;color:var(--ink);text-align:left;display:grid;gap:4px;overflow:hidden}
.poster svg{width:100%;height:auto;display:block}
.poster b{font-family:var(--f-disp);padding:6px 12px 0;line-height:1.15}
.poster span{font-size:.75rem;color:var(--mute);padding:0 12px}
.poster.on{box-shadow:0 0 0 3px var(--acc)}
.theatre{display:grid;gap:18px}
.screen{background:var(--bg);border:10px solid var(--card2);border-radius:14px;min-height:300px;display:grid;place-items:center;padding:clamp(20px,5vw,60px);box-shadow:0 0 80px color-mix(in srgb,var(--acc) 18%,transparent)}
.scene{display:none;margin:0;font-family:var(--f-read);font-size:clamp(1.2rem,2.6vw,1.75rem);line-height:1.6;max-width:44ch;text-align:center}
.scene.on{display:block}
.ctrl{display:flex;flex-wrap:wrap;gap:10px;justify-content:center;align-items:center;font-variant-numeric:tabular-nums}
.ctrl span{min-width:110px;text-align:center;color:var(--mute)}
.stubs{display:grid;grid-template-columns:minmax(0,1.2fr) minmax(0,1fr);gap:24px;align-items:start}
.stub{background:var(--sheet);color:var(--onsheet);border-radius:10px;display:grid;grid-template-columns:minmax(0,1fr) 120px;overflow:hidden}
.stub .main{padding:20px;display:grid;gap:6px;min-width:0}
.stub .main b{font-family:var(--f-disp);font-size:2rem;font-style:italic}
.stub .main p{margin:0}
.stub .side{border-left:3px dashed var(--bg);background:var(--acc);display:grid;place-items:center;padding:12px;text-align:center;gap:8px}
.stub .side .btn{background:var(--onsheet);color:var(--sheet);font-size:.8rem;padding:8px 10px}
.kept ol{padding-left:20px;margin:8px 0 0;display:grid;gap:8px;font-family:var(--f-read)}
@media (max-width:700px){.stubs{grid-template-columns:minmax(0,1fr)}.stub{grid-template-columns:minmax(0,1fr)}.stub .side{border-left:0;border-top:3px dashed var(--bg)}}
'''
    js = '''
const sc=[...document.querySelectorAll('.scene')];let i=1;const kept=['The dream was alive, fueled by unbridled ambition and the dawn of computing.'];
function go(n){i=(n+sc.length)%sc.length;sc.forEach((s,j)=>s.classList.toggle('on',j===i));document.getElementById('count').textContent=`Scene ${i+1} of ${sc.length}`}
document.getElementById('prev').onclick=()=>go(i-1);document.getElementById('next').onclick=()=>go(i+1);
function renderKept(){document.getElementById('kept').innerHTML=kept.map(k=>`<li>${k}</li>`).join('')}
document.getElementById('keep').onclick=()=>{const tx=sc[i].textContent.trim().split(/(?<=[.?!])\\s/)[0];if(!kept.includes(tx))kept.push(tx);renderKept()};
const stub=document.getElementById('stub');
wordsIn(document.getElementById('screen'),k=>{const w=W[k];stub.innerHTML=`<div class="main"><span>${w[0]}, ${w[1]}</span><b>${k}</b><p>${w[2]}</p><p><i>“${w[3]}”</i></p></div><div class="side"><span>Admit one word</span><button class="btn" type="button"></button></div>`;stub.classList.remove('pop');void stub.offsetWidth;stub.classList.add('pop');addBtn(stub.querySelector('button'),k)});
document.querySelectorAll('.poster').forEach(p=>p.onclick=()=>document.querySelectorAll('.poster').forEach(x=>x.classList.toggle('on',x===p)));
go(1);renderKept();document.querySelector('.scene.on [data-k="surge"]').click();
'''
    return page(t, 'Marquee', body, css, js)

# ---------- 3. Spotlight: story cards, sticker popups, sticker wall ----------
def spotlight():
    t = T['spotlight']
    cards = ''.join(f'<div class="card c{i%3}">{p}</div>' for i, p in enumerate(paras('div', 'txt')))
    tl = ''.join(f'<li><button type="button" class="tbtn{" on" if i==0 else ""}">{n}<sup>{c}</sup></button></li>' for i, (n, c) in enumerate(TOPICS))
    body = f'''<div class="wrap grid">
<nav class="topics" aria-label="Topics"><h1>Spotlight</h1><ul>{tl}</ul></nav>
<section class="phone" aria-label="Story reader">
 <div class="bars" id="bars"></div>
 <div class="who"><span class="av"></span><b>Thinking Machines</b><span>ch. 1</span></div>
 <div class="deck" id="deck">{cards}</div>
 <div class="sticker" id="sticker" hidden></div>
 <div class="dock"><button class="btn ghost" id="back" type="button" aria-label="Previous card">Back</button><button class="btn" id="star" type="button">Highlight this card</button><button class="btn ghost" id="fwd" type="button" aria-label="Next card">Next</button></div>
</section>
<section class="wall" aria-label="Collected"><h2>Your wall</h2><p class="mute">Words and lines you collect stick here. Tap a dotted word on a card.</p><div class="stk" id="wall"></div></section>
</div>'''
    css = '''
.grid{display:grid;grid-template-columns:220px minmax(0,380px) minmax(0,1fr);gap:36px;align-items:start}
.topics h1{font-size:3.4rem;line-height:.9;color:var(--acc);margin-bottom:18px}
.topics ul{list-style:none;margin:0;padding:0;display:grid}
.tbtn{background:none;border:0;color:var(--mute);font-family:var(--f-disp);font-size:2rem;text-transform:uppercase;line-height:1.1;padding:0;text-align:left}
.tbtn sup{font-family:var(--f-body);font-size:.8rem;margin-left:4px}
.tbtn.on{color:var(--card3)}
.phone{position:relative;background:var(--screen);border-radius:34px;box-shadow:0 0 0 8px var(--frame);aspect-ratio:9/17;max-width:100%;overflow:hidden;padding:16px;display:flex;flex-direction:column;gap:12px}
.bars{display:flex;gap:4px}
.bars i{flex:1;height:3px;border-radius:3px;background:var(--line)}
.bars i.on{background:var(--ink)}
.who{display:flex;gap:8px;align-items:center;font-size:.85rem}
.who span:last-child{color:var(--mute)}
.av{width:26px;height:26px;border-radius:50%;background:var(--card3)}
.deck{flex:1;display:grid;position:relative;z-index:2}
.card{display:none;border-radius:22px;padding:24px;align-content:center;font-family:var(--f-read);font-size:1.35rem;line-height:1.5}
.card.on{display:grid}
.c0{background:var(--card1);color:var(--oncard1)}.c1{background:var(--card3);color:var(--oncard3)}.c2{background:var(--card2);color:var(--ink)}
.card .word{text-decoration-color:currentColor}
.card .hl{background:var(--bg);color:var(--card3)}
.card.starred{box-shadow:inset 0 0 0 4px var(--ink)}
.taps{position:absolute;inset:80px 0 80px;display:grid;grid-template-columns:1fr 1fr;z-index:1}
.taps button{background:none;border:0}
.deck .card *{position:relative;z-index:3}
.dock{display:flex;justify-content:center;gap:8px}
.sticker{position:absolute;left:24px;right:24px;bottom:84px;z-index:5;background:var(--sheet);color:var(--onsheet);padding:16px;border-radius:16px;transform:rotate(-3deg);display:grid;gap:6px;box-shadow:6px 6px 0 var(--acc)}
.sticker b{font-family:var(--f-disp);font-size:2rem;text-transform:uppercase;line-height:1}
.sticker p{margin:0;font-size:.9rem}
.sticker .row{display:flex;gap:8px}
.sticker .btn{background:var(--onsheet);color:var(--sheet)}
.wall h2{font-size:3rem;text-transform:uppercase}
.stk{display:flex;flex-wrap:wrap;gap:14px;margin-top:18px}
.stk span{padding:12px 16px;border-radius:12px;font-family:var(--f-disp);font-size:1.4rem;text-transform:uppercase}
.stk span:nth-child(3n){background:var(--card1);color:var(--oncard1);transform:rotate(2deg)}
.stk span:nth-child(3n+1){background:var(--card3);color:var(--oncard3);transform:rotate(-2deg)}
.stk span:nth-child(3n+2){background:var(--card2);color:var(--ink)}
.stk span.line{font-family:var(--f-read);text-transform:none;font-size:1rem;max-width:34ch}
@media (max-width:980px){.grid{grid-template-columns:minmax(0,1fr)}.phone{max-width:380px;margin:0 auto;width:100%}.topics ul{display:flex;flex-wrap:wrap;gap:4px 16px}.tbtn{font-size:1.4rem}}
'''
    js = '''
const cs=[...document.querySelectorAll('.card')];let i=0;const bars=document.getElementById('bars');bars.innerHTML=cs.map(()=>'<i></i>').join('');
const wall=document.getElementById('wall');const items=[{t:'ephemeral'},{t:'brittle'},{t:'Can a machine be built to think?',l:1}];
function renderWall(){wall.innerHTML=items.map(x=>`<span class="${x.l?'line':''}">${x.t}</span>`).join('')}
function go(n){i=Math.max(0,Math.min(cs.length-1,n));cs.forEach((c,j)=>c.classList.toggle('on',j===i));[...bars.children].forEach((b,j)=>b.classList.toggle('on',j<=i));document.getElementById('sticker').hidden=true}
document.getElementById('back').onclick=()=>go(i-1);document.getElementById('fwd').onclick=()=>go(i+1);
document.getElementById('star').onclick=()=>{cs[i].classList.add('starred');const tx=cs[i].textContent.trim().split(/(?<=[.?!])\\s/)[0];if(!items.some(x=>x.t===tx))items.push({t:tx,l:1});renderWall()};
const st=document.getElementById('sticker');
wordsIn(document.getElementById('deck'),k=>{const w=W[k];st.innerHTML=`<b>${k}</b><span>${w[0]}</span><p>${w[2]}</p><p><i>${w[3]}</i></p><div class="row"><button class="btn" type="button"></button><button class="btn ghost" type="button">Close</button></div>`;st.hidden=false;const [a,c]=st.querySelectorAll('button');addBtn(a,k,()=>{if(!items.some(x=>x.t===k))items.push({t:k});renderWall()});c.onclick=()=>st.hidden=true});
document.querySelectorAll('.tbtn').forEach(b=>b.onclick=()=>document.querySelectorAll('.tbtn').forEach(x=>x.classList.toggle('on',x===b)));
go(1);renderWall();document.querySelector('.card.on [data-k="threshold"]').click();
'''
    return page(t, 'Spotlight', body, css, js)

# ---------- 4. Grove: topic bubble garden + inline unfolding words ----------
def grove():
    t = T['grove']
    cols = ['card1', 'card3', 'acc', 'ok', 'card1', 'card3']
    pos = [(30, 38, 150), (66, 30, 112), (58, 72, 100), (20, 76, 88), (84, 68, 96), (86, 22, 70)]
    bub = ''.join(f'<button type="button" class="bub" style="left:{x}%;top:{y}%;width:{s}px;height:{s}px;background:var(--{c})"><b>{n}</b><span>{k}</span></button>' for (n, k), (x, y, s), c in zip(TOPICS, pos, cols))
    ps = ''.join(paras())
    body = f'''<div class="wrap">
<header class="top"><h1>Grove</h1><p class="mute">Your topics grow as you read. Bigger circles hold more scripts.</p></header>
<section class="garden" aria-label="Topics">{bub}</section>
<div class="cols">
<section class="scripts"><h2>History of tech</h2>
 <button class="sc on" type="button"><b>The Long Road to Thinking Machines</b><span>6 chapters, 2 read</span><i style="--p:33%"></i></button>
 <button class="sc" type="button"><b>How the Internet Was Wired</b><span>5 chapters, new</span><i style="--p:0%"></i></button>
 <button class="sc" type="button"><b>Engines of the Industrial Age</b><span>7 chapters, finished</span><i style="--p:100%"></i></button>
</section>
<article class="read" id="read"><h2>The dream</h2><p class="mute meta">Chapter 1 of 6. Tap a dotted word and it opens right under its paragraph.</p>{ps}
 <div class="tools"><button class="btn" id="hlbtn" type="button">Highlight selected text</button></div>
</article>
</div>
<section><h2 class="pressed-h">Pressed leaves</h2><div class="pressed" id="pressed"></div></section>
</div>'''
    css = '''
.top{display:flex;flex-wrap:wrap;gap:8px 30px;align-items:baseline}
.top h1{font-size:clamp(2.6rem,7vw,4.4rem)}
.garden{position:relative;height:340px;margin:12px 0 36px;border-radius:40px;background:radial-gradient(circle at 50% 50%,var(--card2),transparent 70%)}
.bub{position:absolute;transform:translate(-50%,-50%);border:0;border-radius:50%;display:grid;place-content:center;text-align:center;color:var(--onacc);padding:8px}
.bub b{font-size:.85rem;line-height:1.1}
.bub span{font-size:.75rem}
.cols{display:grid;grid-template-columns:280px minmax(0,1fr);gap:40px;align-items:start}
.scripts{display:grid;gap:10px}
.scripts h2{font-size:1.4rem}
.sc{border:0;border-radius:24px;background:var(--card2);color:var(--ink);text-align:left;padding:16px;display:grid;gap:4px}
.sc span{font-size:.8rem;color:var(--mute)}
.sc i{height:6px;border-radius:9px;background:linear-gradient(90deg,var(--acc) var(--p),var(--line) var(--p))}
.sc.on{box-shadow:inset 0 0 0 2px var(--acc)}
.read{font-family:var(--f-read);font-size:1.1rem;line-height:1.85;max-width:64ch;display:grid;gap:14px}
.read p{margin:0}
.read h2{font-size:2.6rem}
.meta{font-family:var(--f-body);font-size:.85rem}
.unfold{font-family:var(--f-body);background:var(--sheet);color:var(--onsheet);border-radius:28px 28px 28px 6px;padding:18px 20px;display:grid;gap:6px;font-size:.95rem;line-height:1.5}
.unfold b{font-family:var(--f-disp);font-size:1.5rem;font-weight:400}
.unfold p{margin:0}
.unfold .row{display:flex;gap:8px;flex-wrap:wrap}
.unfold .btn{background:var(--onsheet);color:var(--sheet)}
.pressed-h{margin:48px 0 16px;font-size:1.6rem}
.pressed{display:grid;grid-template-columns:repeat(auto-fill,minmax(200px,1fr));gap:14px}
.pressed div{border-radius:50% 50% 50% 8px / 40% 40% 40% 8px;padding:26px 22px;min-height:130px;display:grid;align-content:center;gap:4px}
.pressed div:nth-child(odd){background:var(--card1);color:var(--oncard1)}
.pressed div:nth-child(even){background:var(--card3);color:var(--oncard3)}
.pressed b{font-family:var(--f-disp);font-size:1.3rem;font-weight:400}
.pressed span{font-size:.82rem}
@media (max-width:820px){.cols{grid-template-columns:minmax(0,1fr)}.garden{height:300px}.bub{scale:.8}}
'''
    js = '''
const rd=document.getElementById('read');let open=null;
function renderPressed(){document.getElementById('pressed').innerHTML=[...saved].map(k=>`<div><b>${k}</b><span>${W[k]?W[k][2]:'Saved from an earlier script'}</span></div>`).join('')}
wordsIn(rd,(k,b)=>{open&&open.remove();const w=W[k];const d=document.createElement('div');d.className='unfold pop';d.innerHTML=`<span>${w[0]}, ${w[1]}</span><b>${k}</b><p>${w[2]}</p><p><i>“${w[3]}”</i></p><div class="row"><button class="btn" type="button"></button><button class="btn ghost" type="button">Fold away</button></div>`;b.closest('p').after(d);open=d;const [a,c]=d.querySelectorAll('button');addBtn(a,k,renderPressed);c.onclick=()=>{d.remove();b.classList.remove('on')}});
document.getElementById('hlbtn').onclick=()=>highlightSelection(rd);
document.querySelectorAll('.sc').forEach(s=>s.onclick=()=>document.querySelectorAll('.sc').forEach(x=>x.classList.toggle('on',x===s)));
renderPressed();document.querySelector('[data-k="intoxicating"]').click();
'''
    return page(t, 'Grove', body, css, js)

# ---------- 5. Tidepool: three-pane study desk ----------
def tidepool():
    t = T['tidepool']
    tree = ''.join(f'<li><button type="button" class="tn{" on" if i==0 else ""}">{n}<span>{c}</span></button>' + ('<ul><li class="cur">The Long Road to Thinking Machines</li><li>How the Internet Was Wired</li><li>Engines of the Industrial Age</li></ul>' if i == 0 else '') + '</li>' for i, (n, c) in enumerate(TOPICS))
    ps = ''.join(paras())
    tabs = ''.join(f'<button type="button" class="tab{" on" if i==0 else ""}">{n}</button>' for i, n in enumerate(['1 The dream', '2 First winter', '3 Rules and boom', '4 Quiet builders', '5 Explosion', '6 Language']))
    body = f'''<div class="desk">
<aside class="side"><div class="logo">Tidepool</div><input id="q" class="q" type="search" placeholder="Search scripts" aria-label="Search scripts"><ul class="tree">{tree}</ul><div class="wave" aria-hidden="true"></div></aside>
<main class="center">
 <div class="tabs">{tabs}</div>
 <article class="doc" id="doc"><h1>The Long Road to Thinking Machines</h1><p class="mute byline">History of tech. Read time 14 min. You are 33% through.</p>{ps}</article>
 <div class="selbar"><button class="btn" id="hlbtn" type="button">Highlight selection</button><span class="mute" id="hm">Select text in the script to highlight it.</span></div>
</main>
<aside class="dict">
 <section class="panel" id="panel"></section>
 <section class="queue"><div class="qh"><h2>Mnemo queue</h2><span class="mute" id="qc"></span></div><ul id="ql"></ul><button class="btn" id="send" type="button">Send queue to Mnemo</button></section>
</aside>
</div>'''
    css = '''
.desk{display:grid;grid-template-columns:240px minmax(0,1fr) 320px;min-height:100%;max-width:1440px;margin:0 auto}
.side{background:var(--screen);padding:22px max(16px,env(safe-area-inset-left,0px));display:grid;gap:14px;align-content:start;position:relative;overflow:hidden}
.logo{font-family:var(--f-disp);font-weight:700;font-size:1.5rem;color:var(--acc)}
.q{background:var(--card2);border:1px solid var(--line);color:var(--ink);border-radius:10px;padding:9px 12px;font:inherit}
.q:focus-visible{outline:2px solid var(--focus)}
.tree{list-style:none;margin:0;padding:0;display:grid;gap:2px;position:relative;z-index:1}
.tn{width:100%;display:flex;justify-content:space-between;background:none;border:0;color:var(--ink);padding:8px 10px;border-radius:8px;text-align:left}
.tn span{color:var(--mute);font-variant-numeric:tabular-nums}
.tn.on{background:var(--card2)}
.tree ul{list-style:none;padding:4px 0 8px 18px;margin:0;display:grid;gap:6px;font-size:.85rem;color:var(--mute);border-left:2px solid var(--line);margin-left:12px}
.tree .cur{color:var(--acc)}
.wave{position:absolute;inset:auto 0 0;height:90px;background:radial-gradient(60px 24px at 30px 0,transparent 98%,var(--card1)) 0 0/60px 90px repeat-x;opacity:.55}
.center{padding:20px clamp(16px,4vw,48px) 40px;display:grid;gap:16px;align-content:start;min-width:0}
.tabs{display:flex;gap:6px;overflow-x:auto;padding-bottom:4px}
.tab{white-space:nowrap;border:1px solid var(--line);background:none;color:var(--mute);border-radius:8px;padding:6px 10px;font-size:.82rem}
.tab.on{background:var(--acc);color:var(--onacc);border-color:var(--acc)}
.doc{font-family:var(--f-read);font-size:1rem;line-height:1.85;max-width:66ch;display:grid;gap:14px}
.doc h1{font-size:clamp(1.8rem,3.4vw,2.6rem);line-height:1.05}
.doc p{margin:0}
.byline{font-family:var(--f-body);font-size:.85rem}
.selbar{position:sticky;bottom:12px;display:flex;gap:12px;align-items:center;flex-wrap:wrap;background:var(--card2);border:1px solid var(--line);border-radius:14px;padding:10px 12px;max-width:66ch;font-size:.85rem}
.dict{background:var(--screen);padding:22px max(16px,env(safe-area-inset-right,0px)) 22px 20px;display:grid;gap:22px;align-content:start}
.panel{display:grid;gap:8px}
.panel .w{font-family:var(--f-disp);font-size:2.2rem;font-weight:700;color:var(--acc);line-height:1}
.panel p{margin:0}
.panel .ex{background:var(--card2);border-left:3px solid var(--card3);padding:10px 12px;border-radius:0 10px 10px 0;font-family:var(--f-read);font-style:italic;font-size:.92rem}
.panel .btn{justify-self:start}
.queue{display:grid;gap:10px;border-top:1px solid var(--line);padding-top:18px}
.qh{display:flex;justify-content:space-between;align-items:baseline}
.qh h2{font-size:1.15rem}
.queue ul{list-style:none;margin:0;padding:0;display:grid;gap:6px}
.queue li{display:flex;justify-content:space-between;gap:8px;background:var(--card2);padding:8px 12px;border-radius:10px;font-size:.88rem}
.queue li span{color:var(--mute);font-size:.78rem}
@media (max-width:1000px){.desk{grid-template-columns:minmax(0,1fr)}.side,.dict{padding-left:max(16px,env(safe-area-inset-left,0px));padding-right:max(16px,env(safe-area-inset-right,0px))}.wave{display:none}}
'''
    js = '''
const panel=document.getElementById('panel');let sent=new Set(['ephemeral','brittle']);
function renderQ(){const q=[...saved].filter(k=>!sent.has(k));document.getElementById('ql').innerHTML=q.length?q.map(k=>`<li><b>${k}</b><span>${W[k][0]}</span></li>`).join(''):'<li><span>Nothing waiting. Add a word from the dictionary above.</span></li>';document.getElementById('qc').textContent=q.length+' waiting'}
document.getElementById('send').onclick=()=>{saved.forEach(k=>sent.add(k));renderQ();document.getElementById('send').textContent='Sent to Mnemo'};
wordsIn(document.getElementById('doc'),k=>{const w=W[k];panel.innerHTML=`<span class="mute">Dictionary</span><div class="w">${k}</div><span class="mute">${w[0]}, ${w[1]}</span><p>${w[2]}</p><p class="ex">${w[3]}</p><button class="btn" type="button"></button>`;addBtn(panel.querySelector('button'),k,()=>{document.getElementById('send').textContent='Send queue to Mnemo';renderQ()})});
document.getElementById('hlbtn').onclick=()=>{document.getElementById('hm').textContent=highlightSelection(document.getElementById('doc'))?'Highlighted.':'Select a few words inside one paragraph first.'};
document.querySelectorAll('.tab').forEach(b=>b.onclick=()=>document.querySelectorAll('.tab').forEach(x=>x.classList.toggle('on',x===b)));
document.querySelectorAll('.tn').forEach(b=>b.onclick=()=>document.querySelectorAll('.tn').forEach(x=>x.classList.toggle('on',x===b)));
saved.add('scathing');renderQ();document.querySelector('[data-k="scathing"]').click();
'''
    return page(t, 'Tidepool', body, css, js)

for name, fn in [('nocturne', nocturne), ('marquee', marquee), ('spotlight', spotlight), ('grove', grove), ('tidepool', tidepool)]:
    open(os.path.join(D, name + '.html'), 'w').write(fn())
print('ok')
