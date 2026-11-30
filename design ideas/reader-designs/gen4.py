import os
from gen import THEMES, D
T = {t['slug']: t for t in THEMES}
SK = ['tidepool', 'nocturne', 'grove', 'marquee']
fonts = '&'.join(T[s]['fonts'] for s in SK)
skin_css = '\n'.join(f'html[data-skin="{s}"]{{{T[s]["tokens"]}}}' for s in SK)

def art(s, cls):
    return T[s]['art'].replace('class="art"', f'class="cover {cls} cv-{s}"').replace('preserveAspectRatio="xMidYMid slice"', 'preserveAspectRatio="xMidYMid slice"')

covers = lambda c: ''.join(art(s, c) for s in SK)

ICON = {
 'prev': '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 5h2v14H6zM20 5v14L9 12z"/></svg>',
 'next': '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M16 5h2v14h-2zM4 5v14l11-7z"/></svg>',
 'play': '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M7 4v16l13-8z"/></svg>',
 'pause': '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 4h4v16H6zM14 4h4v16h-4z"/></svg>',
 'moon': '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 15A8 8 0 0 1 9 4a8 8 0 1 0 11 11z"/></svg>',
 'back10': '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5V2L7 6l5 4V7a6 6 0 1 1-6 6H4a8 8 0 1 0 8-8z"/></svg>',
}
def pp(cls='pp'):
    return f'<button type="button" class="{cls} js-pp" aria-label="Pause">{ICON["pause"]}</button>'

html = f'''<title>Fasaha listening</title>
<meta name="claude:viewport-fit-sides" content="cover">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?{fonts}&display=swap">
<style>
/* Fasaha listening: where the player lives when you leave the reader. Phone mock-ups side by side. */
:root{{color-scheme:dark;{T['tidepool']['tokens']};--sys:#1b1c1f;--sysink:#e8e9ec;--sysmute:#9a9ca3;--wall:#2a2c31}}
{skin_css}
*{{box-sizing:border-box}}
html,body{{overflow-x:clip}}
body{{background:var(--bg);color:var(--ink);font-family:var(--f-body);margin:0;line-height:1.5}}
.wrap{{max-width:1240px;margin:0 auto;padding-block:36px 64px;padding-left:max(16px,env(safe-area-inset-left,0px));padding-right:max(16px,env(safe-area-inset-right,0px))}}
h1,h2,h3{{font-family:var(--f-disp);font-weight:var(--disp-w);margin:0;text-wrap:balance}}
.intro{{display:flex;flex-wrap:wrap;justify-content:space-between;gap:16px;align-items:end;margin-bottom:20px}}
.intro h1{{font-size:clamp(2rem,5vw,3rem);line-height:1}}
.intro p{{max-width:52ch;margin:0;color:var(--mute)}}
.skins{{display:flex;flex-wrap:wrap;gap:10px;align-items:center;margin-bottom:32px}}
.skins span{{color:var(--mute);font-size:.9rem}}
.skin{{display:flex;align-items:center;gap:8px;border:1px solid var(--line);background:var(--card2);color:var(--ink);border-radius:99px;padding:6px 14px 6px 6px;font:inherit;font-size:.9rem;cursor:pointer}}
.skin i{{width:24px;height:24px;border-radius:50%;background:linear-gradient(135deg,var(--a) 50%,var(--b) 50%)}}
.skin[aria-pressed="true"]{{box-shadow:0 0 0 2px var(--acc);border-color:var(--acc)}}
button:focus-visible{{outline:2px solid var(--focus);outline-offset:2px}}
.phones{{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,300px),1fr));gap:28px;align-items:start}}
.phone{{position:relative;border-radius:36px;min-height:640px;max-width:360px;width:100%;margin:0 auto;overflow:hidden;box-shadow:0 0 0 8px var(--frame);display:flex;flex-direction:column}}
.cap{{margin:14px 6px 0;font-size:.88rem;color:var(--mute);max-width:46ch}}
.cap b{{color:var(--ink)}}
.cover{{display:none;width:100%;height:100%;object-fit:cover}}
html[data-skin="tidepool"] .cv-tidepool,html[data-skin="nocturne"] .cv-nocturne,html[data-skin="grove"] .cv-grove,html[data-skin="marquee"] .cv-marquee{{display:block}}
.ic svg,.pp svg,.big svg{{width:22px;height:22px;fill:currentColor;display:block}}
.ic{{background:none;border:0;color:inherit;padding:8px;border-radius:50%;cursor:pointer}}
.pp{{border:0;border-radius:50%;width:44px;height:44px;display:grid;place-items:center;background:var(--acc);color:var(--onacc);cursor:pointer}}
.chip2{{border:0;border-radius:99px;padding:4px 10px;font:inherit;font-size:.75rem;font-weight:700;background:color-mix(in srgb,currentColor 14%,transparent);color:inherit;cursor:pointer}}
/* 1 shade */
.shade{{background:var(--wall);padding:14px 12px;gap:10px}}
.qs{{display:grid;grid-template-columns:repeat(4,1fr);gap:8px}}
.qs i{{height:48px;border-radius:16px;background:var(--sys)}}
.clock{{color:var(--sysink);font-size:.8rem;display:flex;justify-content:space-between;padding:0 6px}}
.media{{position:relative;border-radius:26px;overflow:hidden;color:#fff;min-height:170px;display:grid}}
.media .bgart{{position:absolute;inset:0}}
.media .bgart::after{{content:"";position:absolute;inset:0;background:linear-gradient(90deg,rgb(0 0 0 / .72),rgb(0 0 0 / .3))}}
.media .in{{position:relative;padding:14px 16px;display:grid;gap:8px;align-content:space-between}}
.mrow{{display:flex;justify-content:space-between;align-items:center;gap:8px}}
.app{{display:flex;align-items:center;gap:6px;font-size:.75rem;opacity:.9}}
.app i{{width:16px;height:16px;border-radius:5px;background:var(--acc)}}
.media b{{font-size:1.02rem;display:block;line-height:1.25}}
.media span.sub{{font-size:.8rem;opacity:.8}}
.ctl{{display:flex;align-items:center;gap:2px}}
.media .pp{{background:#fff;color:#111}}
.seek{{height:4px;border-radius:4px;background:rgb(255 255 255 / .3);position:relative}}
.seek i{{position:absolute;inset:0 auto 0 0;width:38%;background:#fff;border-radius:4px}}
.note{{background:var(--sys);color:var(--sysink);border-radius:22px;padding:12px 14px;font-size:.8rem}}
.note span{{color:var(--sysmute)}}
/* 2 lock */
.lock{{background:radial-gradient(120% 70% at 50% 0%,color-mix(in srgb,var(--acc) 30%,var(--bg)),var(--bg));padding:26px 16px 16px;color:var(--ink);gap:14px}}
.ltime{{text-align:center;font-family:var(--f-disp);font-size:4.2rem;line-height:1;font-variant-numeric:tabular-nums}}
.ldate{{text-align:center;color:var(--mute);margin-top:-8px}}
.lplayer{{margin-top:auto;border-radius:28px;overflow:hidden;position:relative;color:#fff}}
.lplayer .bgart{{position:absolute;inset:0}}
.lplayer .bgart::after{{content:"";position:absolute;inset:0;background:rgb(0 0 0 / .55)}}
.lplayer .in{{position:relative;padding:18px;display:grid;gap:10px}}
.lplayer .now{{font-family:var(--f-read);font-size:.95rem;line-height:1.45;padding:10px 12px;border-radius:14px;background:rgb(0 0 0 / .35)}}
.lplayer .ctl{{justify-content:space-between}}
.lplayer .pp{{width:54px;height:54px;background:#fff;color:#111}}
.unlock{{text-align:center;font-size:.75rem;color:var(--mute)}}
/* 3 in app */
.inapp{{background:var(--screen);padding:16px;gap:12px}}
.top{{display:flex;justify-content:space-between;color:var(--mute);font-size:.8rem}}
.reader{{font-family:var(--f-read);font-size:.98rem;line-height:1.7;display:grid;gap:10px}}
.reader p{{margin:0}}
.speaking{{background:var(--hl);color:var(--onhl);border-radius:4px;box-shadow:0 0 0 2px var(--hl)}}
.mini{{margin-top:auto;display:flex;align-items:center;gap:10px;background:var(--card2);border-radius:22px;padding:8px 8px 8px 8px;position:relative;overflow:hidden}}
.mini .th{{width:44px;height:44px;border-radius:12px;overflow:hidden;flex:none}}
.mini div.t{{min-width:0;flex:1}}
.mini b{{display:block;font-size:.85rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}}
.mini span{{font-size:.72rem;color:var(--mute)}}
.mini .bar{{position:absolute;left:0;right:0;bottom:0;height:3px;background:var(--line)}}
.mini .bar i{{position:absolute;inset:0 auto 0 0;width:38%;background:var(--acc)}}
/* 4 full player */
.full{{background:var(--sheet);color:var(--onsheet);padding:18px;gap:14px}}
.full .grab{{width:40px;height:5px;border-radius:5px;background:currentColor;opacity:.3;margin:0 auto}}
.full .cov{{border-radius:24px;overflow:hidden;aspect-ratio:1.4;max-width:100%}}
.full h3{{font-size:1.35rem;line-height:1.15}}
.full .sub{{opacity:.75;font-size:.85rem}}
.full .seek{{background:color-mix(in srgb,var(--onsheet) 22%,transparent)}}
.full .seek i{{background:var(--onsheet)}}
.times{{display:flex;justify-content:space-between;font-size:.75rem;opacity:.75;font-variant-numeric:tabular-nums}}
.big{{display:flex;justify-content:space-between;align-items:center}}
.big .pp{{width:64px;height:64px;background:var(--onsheet);color:var(--sheet)}}
.big .pp svg{{width:28px;height:28px}}
.opts{{display:grid;grid-template-columns:1fr 1fr;gap:8px}}
.opt{{border:0;border-radius:16px;padding:10px 12px;text-align:left;font:inherit;background:color-mix(in srgb,var(--onsheet) 10%,transparent);color:inherit;cursor:pointer}}
.opt span{{display:block;font-size:.72rem;opacity:.7}}
.opt b{{font-size:.95rem}}
.specs{{margin-top:44px;display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,260px),1fr));gap:18px}}
.spec{{background:var(--card2);border-radius:20px;padding:18px}}
.spec h3{{font-size:1.1rem;margin-bottom:8px}}
.spec ul{{margin:0;padding-left:18px;color:var(--mute);display:grid;gap:4px;font-size:.92rem}}
.spec li b{{color:var(--ink);font-weight:600}}
</style>
<div class="wrap">
 <div class="intro"><h1>Listening in Fasaha</h1><p>Press Listen and Fasaha keeps reading aloud when you turn the screen off, leave the app or open another one. Here are the 4 places the player appears.</p></div>
 <div class="skins"><span>Theme</span>
  <button type="button" class="skin" data-s="tidepool" aria-pressed="true" style="--a:#0a2e38;--b:#62e3e0"><i></i>Tidepool</button>
  <button type="button" class="skin" data-s="nocturne" aria-pressed="false" style="--a:#11203a;--b:#f3c96a"><i></i>Nocturne</button>
  <button type="button" class="skin" data-s="grove" aria-pressed="false" style="--a:#13271f;--b:#d8ec7a"><i></i>Grove</button>
  <button type="button" class="skin" data-s="marquee" aria-pressed="false" style="--a:#3a111c;--b:#f2b33d"><i></i>Marquee</button>
 </div>
 <div class="phones">
  <div><section class="phone shade" aria-label="Notification shade">
   <div class="clock"><span>21:42</span><span>78%</span></div>
   <div class="qs"><i></i><i></i><i></i><i></i></div>
   <div class="media"><div class="bgart">{covers('a')}</div><div class="in">
     <div class="mrow"><span class="app"><i></i>Fasaha</span><button type="button" class="chip2" aria-label="Back 10 seconds">−10s</button></div>
     <div><b>Chapter 2: Hype and the first winter</b><span class="sub">The Long Road to Thinking Machines</span></div>
     <div class="mrow"><div class="ctl"><button type="button" class="ic" aria-label="Previous sentence">{ICON['prev']}</button>{pp()}<button type="button" class="ic" aria-label="Next sentence">{ICON['next']}</button></div><button type="button" class="ic" aria-label="Sleep timer">{ICON['moon']}</button></div>
     <div class="seek"><i></i></div>
   </div></div>
   <div class="note"><b>Mnemo</b><br><span>14 cards are due today</span></div>
  </section><p class="cap"><b>Notification.</b> It stays while Fasaha is reading. The picture is the theme's illustration, and the title is the chapter. Previous and next jump one sentence, −10s goes back 10 seconds, and the moon sets the sleep timer. Speed is changed in the full player.</p></div>

  <div><section class="phone lock" aria-label="Lock screen">
   <div class="ltime">21:42</div><div class="ldate">Sunday, 30 November</div>
   <div class="lplayer"><div class="bgart">{covers('b')}</div><div class="in">
     <span class="app"><i style="width:16px;height:16px;border-radius:5px;background:var(--acc)"></i>Fasaha</span>
     <div><b>Chapter 2: Hype and the first winter</b><br><span style="opacity:.8;font-size:.8rem">The Long Road to Thinking Machines</span></div>
     <div class="now">“The laboratory corridors grew cold, and the once-boisterous dreamers fell silent.”</div>
     <div class="seek"><i></i></div>
     <div class="ctl"><button type="button" class="ic" aria-label="Back 10 seconds">{ICON['back10']}</button><button type="button" class="ic" aria-label="Previous sentence">{ICON['prev']}</button>{pp()}<button type="button" class="ic" aria-label="Next sentence">{ICON['next']}</button><button type="button" class="ic" aria-label="Sleep timer">{ICON['moon']}</button></div>
   </div></div>
   <div class="unlock">Swipe up to open the reader at this sentence</div>
  </section><p class="cap"><b>Lock screen.</b> You control it without unlocking. The sentence being read is shown on the card, so you can follow along with the screen dark around it.</p></div>

  <div><section class="phone inapp" aria-label="In-app mini player">
   <div class="top"><span>Back</span><span>Chapter 2: Hype and the first winter</span><span>Aa</span></div>
   <div class="reader">
    <p>Yet as the 1960s unfolded, the intoxicating early promises ran headlong into the harsh limits of reality.</p>
    <p>The Lighthill Report delivered a scathing verdict. <span class="speaking">The laboratory corridors grew cold, and the once-boisterous dreamers fell silent.</span></p>
    <p>Out of the frost of the first winter emerged a pragmatic new paradigm.</p>
   </div>
   <div class="mini"><div class="th">{covers('c')}</div><div class="t"><b>Chapter 2: Hype and the first winter</b><span>Sleep in 18 min</span></div>{pp()}<div class="bar"><i></i></div></div>
  </section><p class="cap"><b>Mini player.</b> It sits above the bottom nav on every screen while audio plays. The sentence being read is lit in the reader. Tap the mini player to open the full player.</p></div>

  <div><section class="phone full" aria-label="Full player">
   <div class="grab"></div>
   <div class="cov">{covers('d')}</div>
   <div><h3>Chapter 2: Hype and the first winter</h3><span class="sub">The Long Road to Thinking Machines</span></div>
   <div class="seek"><i></i></div><div class="times"><span>Sentence 9 of 24</span><span>about 4 min left</span></div>
   <div class="big"><button type="button" class="ic" aria-label="Back 10 seconds">{ICON['back10']}</button><button type="button" class="ic" aria-label="Previous sentence">{ICON['prev']}</button>{pp()}<button type="button" class="ic" aria-label="Next sentence">{ICON['next']}</button><button type="button" class="ic" aria-label="Sleep timer">{ICON['moon']}</button></div>
   <div class="opts">
    <button type="button" class="opt js-speed2"><span>Speed</span><b>1.0×</b></button>
    <button type="button" class="opt js-sleep"><span>Sleep timer</span><b>18 min</b></button>
    <button type="button" class="opt"><span>Voice</span><b>English (UK), female</b></button>
    <button type="button" class="opt"><span>When chapter ends</span><b>Next chapter</b></button>
   </div>
  </section><p class="cap"><b>Full player.</b> A sheet in the theme's sheet colour, with speed, sleep timer, voice, and what happens when the chapter ends.</p></div>
 </div>

 <div class="specs">
  <div class="spec"><h3>Keeps playing when</h3><ul><li>the <b>screen turns off</b></li><li>you <b>leave the app</b> or open another one</li><li>you <b>swipe Fasaha away</b> from recent apps</li></ul></div>
  <div class="spec"><h3>Stops or pauses when</h3><ul><li>you press <b>pause</b>, or swipe the notification away while paused</li><li>the <b>sleep timer</b> ends, or the script ends</li><li>a <b>call</b> comes in (resumes after it)</li><li><b>headphones</b> are unplugged or Bluetooth disconnects</li></ul></div>
  <div class="spec"><h3>Also works with</h3><ul><li><b>Headphone buttons</b> (play and pause, double press for the next sentence)</li><li><b>Bluetooth</b> and <b>car</b> screens</li><li>Picks up at the <b>same sentence</b> after a restart</li></ul></div>
 </div>
</div>
<script>
const root=document.documentElement;
function skin(s){{root.dataset.skin=s;document.querySelectorAll('.skin').forEach(b=>b.setAttribute('aria-pressed',b.dataset.s===s));try{{localStorage.setItem('skin',s)}}catch(e){{}}}}
document.querySelectorAll('.skin').forEach(b=>b.onclick=()=>skin(b.dataset.s));
let s0='tidepool';try{{s0=localStorage.getItem('skin')||s0}}catch(e){{}}skin(s0);
let playing=true;const P={ICON['play']!r},Q={ICON['pause']!r};
function sync(){{document.querySelectorAll('.js-pp').forEach(b=>{{b.innerHTML=playing?Q:P;b.setAttribute('aria-label',playing?'Pause':'Play')}});document.querySelectorAll('.speaking').forEach(s=>s.style.opacity=playing?1:.6)}}
document.querySelectorAll('.js-pp').forEach(b=>b.onclick=()=>{{playing=!playing;sync()}});
const speeds=['0.8×','1.0×','1.2×','1.5×'];let si=1;
document.querySelectorAll('.js-speed,.js-speed2').forEach(b=>b.onclick=()=>{{si=(si+1)%speeds.length;document.querySelectorAll('.js-speed').forEach(x=>x.textContent=speeds[si]);document.querySelectorAll('.js-speed2 b').forEach(x=>x.textContent=speeds[si])}});
const sl=['Off','10 min','20 min','30 min','End of chapter'];let li=2;
document.querySelectorAll('.js-sleep').forEach(b=>b.onclick=()=>{{li=(li+1)%sl.length;b.querySelector('b').textContent=sl[li]}});
sync();
</script>
'''
open(os.path.join(D, 'listening.html'), 'w').write(html)
print('ok')
