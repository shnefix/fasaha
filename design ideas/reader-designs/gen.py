import os
D = os.path.dirname(os.path.abspath(__file__))

PARA = [
 'In the shadow of the Second World War, a quiet revolution began not with steel or fire, but with a question: <h>Can a machine be built to think?</h>',
 'In 1943, Warren McCulloch and Walter Pitts introduced the first mathematical model of an artificial neuron. It was a simple mechanism: weighted inputs, a <w k="threshold">threshold</w>, and a binary on-or-off output. Yet from this single <w k="humble">humble</w> equation, every artificial neural network across history would <w k="descend">descend</w>.',
 'Then came the summer of 1956. That gathering marks the official birth of AI as an academic discipline. Optimism <w k="surge">surged</w>, and the press erupted with sweeping promises. <h>The dream was alive, fueled by <w k="unbridled">unbridled</w> ambition and the dawn of computing.</h>',
 'Yet as the 1960s unfolded, the <w k="intoxicating">intoxicating</w> early promises ran headlong into the harsh limits of reality. The Lighthill Report delivered a <w k="scathing">scathing</w> verdict, and the once-<w k="boisterous">boisterous</w> dreamers fell silent.',
]
WORDS = {
 'threshold': ('noun', '/ˈθreʃ.hoʊld/', 'The level a value must reach before something happens.', 'The alarm only rings once the noise passes a certain threshold.'),
 'humble': ('adjective', '/ˈhʌm.bəl/', 'Simple and modest; not large or important-looking.', 'The company grew from humble beginnings in a garage.'),
 'descend': ('verb', '/dɪˈsend/', 'To come from an earlier ancestor or origin.', 'All modern dogs descend from wolves.'),
 'surge': ('verb', '/sɜːrdʒ/', 'To rise suddenly and strongly.', 'Ticket sales surged after the first review came out.'),
 'unbridled': ('adjective', '/ʌnˈbraɪ.dəld/', 'Wild and uncontrolled, with nothing holding it back.', 'She spoke about the project with unbridled enthusiasm.'),
 'intoxicating': ('adjective', '/ɪnˈtɑːk.sɪ.keɪ.tɪŋ/', 'So exciting that it affects your judgement.', 'The intoxicating smell of fresh bread filled the street.'),
 'scathing': ('adjective', '/ˈskeɪ.ðɪŋ/', 'Severely critical; harsh and cutting.', 'The film received a scathing review in the morning paper.'),
 'boisterous': ('adjective', '/ˈbɔɪ.stər.əs/', 'Noisy, energetic and full of life.', 'A boisterous crowd cheered outside the stadium.'),
}
TOPICS = [('History of tech', 12), ('Science', 8), ('Psychology', 6), ('Space', 5), ('Business', 9), ('Philosophy', 4)]
SCRIPTS = [('The Long Road to Thinking Machines', 'History of tech', '6 chapters', 18, 2),
           ('How the Internet Was Wired', 'History of tech', '5 chapters', 0, 0),
           ('The Mind That Forgets', 'Psychology', '4 chapters', 0, 0)]

def esc(s): return s.replace('"', '&quot;')

def body_html():
    out = []
    for p in PARA:
        p = p.replace('<h>', '<mark class="hl">').replace('</h>', '</mark>')
        import re
        p = re.sub(r'<w k="(\w+)">([^<]+)</w>', r'<button class="word" data-k="\1" type="button">\2</button>', p)
        out.append(f'<p>{p}</p>')
    return '\n'.join(out)

JS = r'''
<script>
const W = %s;
const sheet = document.getElementById('sheet');
let cur = null;
document.querySelectorAll('.word').forEach(b => b.addEventListener('click', () => open(b.dataset.k, b)));
function open(k, b) {
  const w = W[k]; cur = k;
  document.querySelectorAll('.word').forEach(x => x.classList.toggle('on', x === b));
  sheet.querySelector('.s-word').textContent = k;
  sheet.querySelector('.s-pos').textContent = w[0] + '  ' + w[1];
  sheet.querySelector('.s-def').textContent = w[2];
  sheet.querySelector('.s-ex').textContent = w[3];
  const add = sheet.querySelector('.s-add');
  add.textContent = saved.has(k) ? 'Added to Mnemo' : 'Add to Mnemo';
  add.classList.toggle('done', saved.has(k));
  sheet.hidden = false;
}
const saved = new Set();
sheet.querySelector('.s-add').addEventListener('click', e => {
  saved.add(cur); e.currentTarget.textContent = 'Added to Mnemo'; e.currentTarget.classList.add('done');
  document.querySelectorAll('.mn-count').forEach(n => n.textContent = 2 + saved.size);
});
sheet.querySelector('.s-close').addEventListener('click', () => { sheet.hidden = true; document.querySelectorAll('.word').forEach(x => x.classList.remove('on')); });
document.querySelectorAll('.chip').forEach(c => c.addEventListener('click', () => {
  c.parentElement.querySelectorAll('.chip').forEach(x => x.classList.remove('on')); c.classList.add('on');
}));
open('unbridled', document.querySelector('[data-k="unbridled"]'));
</script>''' % (__import__('json').dumps(WORDS))

BASE_CSS = '''
*{box-sizing:border-box}
html,body{overflow-x:clip}
body{background:var(--bg);color:var(--ink);font-family:var(--f-body);margin:0}
.wrap{max-width:1240px;margin:0 auto;padding-block:40px 64px;padding-left:max(16px,env(safe-area-inset-left,0px));padding-right:max(16px,env(safe-area-inset-right,0px))}
.intro{display:flex;flex-wrap:wrap;justify-content:space-between;align-items:end;gap:16px;margin-bottom:36px}
.intro h1{font-family:var(--f-disp);font-size:clamp(2rem,5vw,3.2rem);margin:0;line-height:1;text-wrap:balance}
.intro p{max-width:42ch;margin:0;color:var(--mute);line-height:1.5}
.phones{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,330px),1fr));gap:28px;align-items:start}
.cap{font-size:.85rem;color:var(--mute);margin:12px 4px 0}
.phone{position:relative;background:var(--screen);border-radius:38px;padding:22px 20px 20px;min-height:680px;max-width:380px;margin:0 auto;width:100%;overflow:hidden;display:flex;flex-direction:column;gap:16px;box-shadow:0 0 0 8px var(--frame)}
.status{display:flex;justify-content:space-between;font-size:.72rem;color:var(--mute);font-variant-numeric:tabular-nums}
.top{display:flex;justify-content:space-between;align-items:center}
.brand{font-family:var(--f-disp);font-size:1.15rem}
.pill{font-size:.72rem;padding:5px 10px;border-radius:99px;background:var(--chipbg);color:var(--ink)}
h2{font-family:var(--f-disp);font-weight:var(--disp-w);font-size:2rem;line-height:1.02;margin:0;text-wrap:balance;overflow-wrap:break-word}
.chips{display:flex;flex-wrap:wrap;gap:6px}
.chip{font:inherit;font-size:.78rem;border:1px solid var(--line);background:transparent;color:var(--ink);padding:6px 11px;border-radius:99px;cursor:pointer}
.chip.on{background:var(--acc);border-color:var(--acc);color:var(--onacc)}
.hero{border-radius:24px;padding:18px;background:var(--card1);color:var(--oncard1);position:relative;overflow:hidden;min-height:200px;display:flex;flex-direction:column;justify-content:flex-end;gap:6px}
.hero .art{position:absolute;inset:0}
.hero b{font-family:var(--f-disp);font-size:1.5rem;line-height:1.05;position:relative;font-weight:var(--disp-w)}
.hero small{position:relative;opacity:.85}
.bar{height:5px;border-radius:9px;background:color-mix(in srgb,var(--oncard1) 25%,transparent);position:relative}
.bar i{position:absolute;inset:0 auto 0 0;width:33%;border-radius:9px;background:var(--oncard1)}
.list{display:grid;gap:10px}
.row{display:flex;gap:12px;align-items:center;padding:10px;border-radius:18px;background:var(--card2)}
.row .tile{width:46px;height:46px;border-radius:12px;flex:none}
.row div{min-width:0}
.row b{display:block;font-size:.9rem}
.row span{font-size:.75rem;color:var(--mute)}
.stats{display:grid;grid-template-columns:1fr 1fr 1fr;gap:8px}
.stat{background:var(--card2);border-radius:16px;padding:10px}
.stat span{font-size:.7rem;color:var(--mute);display:block}
.stat b{font-family:var(--f-disp);font-size:1.3rem;font-variant-numeric:tabular-nums}
.nav{margin-top:auto;display:flex;justify-content:space-around;background:var(--card2);border-radius:99px;padding:8px;font-size:.75rem}
.nav span{padding:6px 12px;border-radius:99px;color:var(--mute)}
.nav span.on{background:var(--acc);color:var(--onacc)}
.reader{font-family:var(--f-read);font-size:1.02rem;line-height:1.65;display:grid;gap:12px;overflow:hidden;flex:1}
.reader p{margin:0}
.chap{font-size:.78rem;color:var(--mute)}
.hl{background:var(--hl);color:var(--onhl);padding:1px 2px;border-radius:3px}
.word{font:inherit;color:inherit;background:none;border:0;padding:0;cursor:pointer;text-decoration:underline dotted var(--acc);text-decoration-thickness:2px;text-underline-offset:4px}
.word.on{background:var(--acc);color:var(--onacc);border-radius:4px;text-decoration:none;padding:0 3px}
.sheet{position:absolute;left:12px;right:12px;bottom:12px;background:var(--sheet);color:var(--onsheet);border-radius:26px;padding:20px;display:grid;gap:8px;box-shadow:0 -10px 40px rgb(0 0 0 / .35)}
.s-word{font-family:var(--f-disp);font-size:1.7rem;font-weight:var(--disp-w)}
.s-pos{font-size:.78rem;opacity:.75}
.s-def{margin:0;line-height:1.45}
.s-ex{margin:0;font-family:var(--f-read);font-style:italic;opacity:.85;line-height:1.45;padding:10px 12px;border-radius:14px;background:color-mix(in srgb,var(--onsheet) 9%,transparent)}
.s-btns{display:flex;gap:8px;margin-top:6px}
.s-btns button{font:inherit;font-size:.85rem;font-weight:600;border:0;border-radius:99px;padding:11px 14px;cursor:pointer}
.s-add{flex:1;background:var(--acc);color:var(--onacc)}
.s-add.done{background:var(--ok);color:var(--onacc)}
.s-close{background:transparent;color:var(--onsheet);box-shadow:inset 0 0 0 1px currentColor}
.toolbar{display:flex;gap:6px;justify-content:space-between;font-size:.75rem;color:var(--mute)}
.wcard{border-radius:22px;padding:16px;display:grid;gap:4px}
.wcard b{font-family:var(--f-disp);font-size:1.3rem;font-weight:var(--disp-w)}
.wcard span{font-size:.8rem;opacity:.85}
.quote{border-radius:22px;padding:16px;background:var(--card2);font-family:var(--f-read);line-height:1.5}
.quote small{display:block;font-family:var(--f-body);color:var(--mute);margin-top:8px;font-size:.72rem}
.cta{margin-top:auto;font:inherit;font-weight:600;border:0;border-radius:99px;padding:14px;background:var(--acc);color:var(--onacc);cursor:pointer}
button:focus-visible,.chip:focus-visible{outline:2px solid var(--focus);outline-offset:2px}
@media (prefers-reduced-motion:no-preference){.sheet{animation:up .25s ease-out}@keyframes up{from{transform:translateY(20px);opacity:0}}}
'''

def page(t):
    words_list = ''.join(f'<div class="wcard" style="background:var(--{c});color:var(--on{c})"><b>{w}</b><span>{WORDS[w][2]}</span></div>'
                         for w, c in [('unbridled', 'card1'), ('scathing', 'card3')])
    rows = ''.join(f'<div class="row"><div class="tile" style="background:var(--{c})"></div><div><b>{n}</b><span>{tp}, {ch}</span></div></div>'
                   for (n, tp, ch, _, _), c in zip(SCRIPTS[1:], ['card3', 'acc']))
    chips = ''.join(f'<button type="button" class="chip{" on" if i==0 else ""}">{n}</button>' for i, (n, _) in enumerate(TOPICS))
    return f'''<title>{t["name"]} reader</title>
<meta name="claude:viewport-fit-sides" content="cover">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?{t["fonts"]}&display=swap">
<style>
/* {t["name"]}: {t["concept"]} */
:root{{color-scheme:dark;{t["tokens"]}}}
{BASE_CSS}
{t.get("extra","")}
</style>
<div class="wrap">
 <div class="intro"><h1>{t["name"]}</h1><p>{t["pitch"]} Tap the dotted words in the middle screen to see how the word sheet works.</p></div>
 <div class="phones">
  <div>
  <section class="phone" aria-label="Library screen">
   <div class="status"><span>9:41</span><span>5G</span></div>
   <div class="top"><span class="brand">{t["name"]}</span><span class="pill"><span class="mn-count">3</span> words saved</span></div>
   <h2>{t["greet"]}</h2>
   <div class="chips">{chips}</div>
   <div class="hero">{t["art"]}<small>Continue, chapter 2 of 6</small><b>The Long Road to Thinking Machines</b><div class="bar"><i></i></div></div>
   <div class="list">{rows}</div>
   <div class="nav"><span class="on">Library</span><span>Highlights</span><span>Words</span></div>
  </section><p class="cap">Library: scripts sorted by topic</p></div>
  <div>
  <section class="phone" aria-label="Reader screen">
   <div class="status"><span>9:41</span><span>5G</span></div>
   <div class="toolbar"><span>Back</span><span>Chapter 1: The dream</span><span>Aa</span></div>
   <div class="reader">{body_html()}</div>
   <div class="sheet" id="sheet" hidden>
     <div class="s-word"></div><div class="s-pos"></div>
     <p class="s-def"></p><p class="s-ex"></p>
     <div class="s-btns"><button type="button" class="s-close">Close</button><button type="button" class="s-add">Add to Mnemo</button></div>
   </div>
  </section><p class="cap">Reader: highlights plus tap-to-explain words</p></div>
  <div>
  <section class="phone" aria-label="Highlights screen">
   <div class="status"><span>9:41</span><span>5G</span></div>
   <div class="top"><span class="brand">My highlights</span><span class="pill">History of tech</span></div>
   <div class="stats"><div class="stat"><span>Highlights</span><b>18</b></div><div class="stat"><span>Words</span><b class="mn-count">3</b></div><div class="stat"><span>Scripts</span><b>4</b></div></div>
   <div class="quote">The long road to thinking machines has always been built by those who keep working through the winter.<small>The Long Road to Thinking Machines, conclusion</small></div>
   <div class="quote">Hype overpromises what technology can currently deliver.<small>Conclusion</small></div>
   {words_list}
   <button type="button" class="cta">Send all new words to Mnemo</button>
  </section><p class="cap">Highlights and saved words, ready for Mnemo</p></div>
 </div>
</div>
{JS}
'''

THEMES = [
 dict(slug='nocturne', name='Nocturne', concept='night-sky navy from Anchor and Fable; a crescent moon over hills; serif reading',
  pitch='Calm navy night, a moon over dark hills, and a bookish serif. Made for long, slow reading.',
  greet='Good evening. Pick up where you left off.',
  fonts='family=Fraunces:opsz,wght@9..144,500;9..144,600&family=Literata:ital,wght@0,400;1,400&family=DM+Sans:wght@400;600',
  tokens='--bg:#0b1424;--screen:#11203a;--frame:#1a2a47;--ink:#e9eef8;--mute:#8fa1c2;--line:#2c4166;--chipbg:#1c2f52;--acc:#f3c96a;--onacc:#1a1406;--focus:#f3c96a;--card1:#16324a;--oncard1:#f6e7c1;--card2:#18294a;--card3:#5fa8e8;--oncard3:#0b1424;--hl:#f3c96a33;--onhl:#fbe3a6;--sheet:#f3c96a;--onsheet:#1a1406;--ok:#7ed6a6;--disp-w:500;--f-disp:"Fraunces",Georgia,serif;--f-read:"Literata",Georgia,serif;--f-body:"DM Sans",system-ui,sans-serif',
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#16324a"/><circle cx="230" cy="55" r="26" fill="#f3c96a"/><circle cx="242" cy="47" r="24" fill="#16324a"/><circle cx="60" cy="30" r="2" fill="#f6e7c1"/><circle cx="120" cy="50" r="1.5" fill="#f6e7c1"/><circle cx="170" cy="22" r="2" fill="#f6e7c1"/><path d="M0 150 Q80 100 160 140 T300 120 V200 H0Z" fill="#0f2537"/><path d="M0 175 Q100 140 200 170 T300 160 V200 H0Z" fill="#0a1a28"/></svg>'),
 dict(slug='marquee', name='Marquee', concept='burgundy cinema from Reel; gold, coral and cream blocks; each script is a feature film',
  pitch='A cinema evening: wine-red walls, a golden poster and a sun-and-stripe illustration for each script.',
  greet='Tonight’s feature',
  fonts='family=Playfair+Display:ital,wght@0,700;1,700&family=Source+Serif+4:ital,wght@0,400;1,400&family=Outfit:wght@400;600',
  tokens='--bg:#2a0c14;--screen:#3a111c;--frame:#4b1826;--ink:#fbeee2;--mute:#d6a6a6;--line:#6b2a3a;--chipbg:#56202f;--acc:#f2b33d;--onacc:#2a0c14;--focus:#f2b33d;--card1:#e9a33c;--oncard1:#2a0c14;--card2:#4a1724;--card3:#e0574a;--oncard3:#fbeee2;--hl:#e0574a55;--onhl:#ffe4d8;--sheet:#fbeee2;--onsheet:#2a0c14;--ok:#4f9a6a;--disp-w:700;--f-disp:"Playfair Display",Georgia,serif;--f-read:"Source Serif 4",Georgia,serif;--f-body:"Outfit",system-ui,sans-serif',
  extra='.hero b{font-style:italic}',
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#e9a33c"/><circle cx="200" cy="80" r="70" fill="#c0392b"/><circle cx="215" cy="85" r="34" fill="#2a0c14"/><path d="M110 150 L300 20" stroke="#fbeee2" stroke-width="6"/></svg>'),
 dict(slug='spotlight', name='Spotlight', concept='Stage-style night poster; ink violet with hot pink and lemon; condensed headline type',
  pitch='Loud and graphic like a concert poster: deep violet, hot pink, lemon and big condensed type.',
  greet='READ SOMETHING LOUD',
  fonts='family=Anton&family=Newsreader:ital,wght@0,400;1,400&family=Space+Grotesk:wght@400;600',
  tokens='--bg:#100a24;--screen:#170f33;--frame:#241a4a;--ink:#f4f0ff;--mute:#a79cd0;--line:#3a2d70;--chipbg:#2a1f57;--acc:#ff4f9a;--onacc:#170f33;--focus:#ffe14d;--card1:#ff4f9a;--oncard1:#170f33;--card2:#231848;--card3:#ffe14d;--oncard3:#170f33;--hl:#ffe14d;--onhl:#170f33;--sheet:#ffe14d;--onsheet:#170f33;--ok:#4be0b0;--disp-w:400;--f-disp:"Anton",Impact,sans-serif;--f-read:"Newsreader",Georgia,serif;--f-body:"Space Grotesk",system-ui,sans-serif',
  extra='h2{font-size:2.6rem}.hero b{font-size:2.1rem;text-transform:uppercase}',
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#ff4f9a"/><circle cx="235" cy="60" r="60" fill="#ffe14d"/><circle cx="235" cy="60" r="38" fill="#170f33"/></svg>'),
 dict(slug='grove', name='Grove', concept='Hush forest green; soft pastel bubbles for topics; gentle serif',
  pitch='Quiet forest green with soft pastel circles. Feels like reading in a garden at dusk.',
  greet='What will you read today?',
  fonts='family=Gloock&family=Lora:ital,wght@0,400;1,400&family=Nunito+Sans:wght@400;700',
  tokens='--bg:#0e1d17;--screen:#13271f;--frame:#1c362b;--ink:#eef4e8;--mute:#9db8a6;--line:#2d4a3d;--chipbg:#1f3a2f;--acc:#d8ec7a;--onacc:#13271f;--focus:#d8ec7a;--card1:#f4a582;--oncard1:#2b1a12;--card2:#1b3328;--card3:#b8b5f0;--oncard3:#1c1a3a;--hl:#d8ec7a40;--onhl:#f2f9c8;--sheet:#eef4e8;--onsheet:#13271f;--ok:#7cc6a4;--disp-w:400;--f-disp:"Gloock",Georgia,serif;--f-read:"Lora",Georgia,serif;--f-body:"Nunito Sans",system-ui,sans-serif',
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#f4a582"/><circle cx="210" cy="60" r="44" fill="#b8b5f0"/><circle cx="260" cy="110" r="30" fill="#d8ec7a"/><circle cx="170" cy="115" r="26" fill="#9ad3c0"/></svg>'),
 dict(slug='tidepool', name='Tidepool', concept='Wave/Cove deep teal ocean; cyan swells; rounded geometric sans',
  pitch='Deep ocean teal with cyan waves and rounded type. Clean, modern and easy on the eyes.',
  greet='Dive into a script',
  fonts='family=Bricolage+Grotesque:opsz,wght@12..96,700&family=Merriweather:ital,wght@0,400;1,400&family=Manrope:wght@400;700',
  tokens='--bg:#06222b;--screen:#0a2e38;--frame:#113e4a;--ink:#e6f7f7;--mute:#8fbcc2;--line:#1d5562;--chipbg:#124553;--acc:#62e3e0;--onacc:#06222b;--focus:#ffd166;--card1:#127a8c;--oncard1:#e6f7f7;--card2:#0f3a46;--card3:#ffd166;--oncard3:#06222b;--hl:#62e3e033;--onhl:#c9fbfa;--sheet:#62e3e0;--onsheet:#06222b;--ok:#ffd166;--disp-w:700;--f-disp:"Bricolage Grotesque",system-ui,sans-serif;--f-read:"Merriweather",Georgia,serif;--f-body:"Manrope",system-ui,sans-serif',
  extra='.reader{font-size:.95rem}',
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#127a8c"/><path d="M0 90 Q50 60 100 90 T200 90 T300 90 V200 H0Z" fill="#2aa7b5"/><path d="M0 125 Q50 100 100 125 T200 125 T300 125 V200 H0Z" fill="#0e5d6b"/><circle cx="240" cy="40" r="18" fill="#ffd166"/></svg>'),
]
for t in (THEMES if __name__ == '__main__' else []):
    open(os.path.join(D, t['slug'] + '.html'), 'w').write(page(t))
print('ok')
