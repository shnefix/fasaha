import os
from gen import THEMES, page, D
T = {t['slug']: t for t in THEMES}
SKINS = ['tidepool', 'nocturne', 'grove', 'marquee']
main = dict(T['tidepool'])
main['name'] = 'Tidepool'
main['fonts'] = '&'.join(T[s]['fonts'] for s in SKINS)
main['art'] = ''.join(T[s]['art'].replace('class="art"', f'class="art art-{s}"') for s in SKINS)
skin_css = '\n'.join(f'html[data-skin="{s}"]{{{T[s]["tokens"]}}}' for s in SKINS)
skin_css += '\n.art{display:none}' + ''.join(f'\nhtml[data-skin="{s}"] .art-{s}{{display:block}}' for s in SKINS)
skin_css += '''
.skins{display:flex;flex-wrap:wrap;gap:10px;align-items:center;margin:-16px 0 32px}
.skins span{color:var(--mute);font-size:.9rem}
.skin{display:flex;align-items:center;gap:8px;border:1px solid var(--line);background:var(--card2);color:var(--ink);border-radius:99px;padding:6px 14px 6px 6px;font:inherit;font-size:.9rem;cursor:pointer}
.skin i{width:24px;height:24px;border-radius:50%;background:linear-gradient(135deg,var(--a) 50%,var(--b) 50%)}
.skin[aria-pressed="true"]{border-color:var(--acc);box-shadow:0 0 0 2px var(--acc)}
.skin:focus-visible{outline:2px solid var(--focus);outline-offset:2px}
'''
main['extra'] = T['tidepool'].get('extra', '') + skin_css
main['pitch'] = 'Your reading app in Tidepool style. Switch to the Nocturne, Grove or Marquee colours with the buttons below.'
html = page(main)
html = html.replace('<title>Tidepool reader</title>', '<title>Tidepool reader</title>')
sw = {'tidepool': ('#0a2e38', '#62e3e0'), 'nocturne': ('#11203a', '#f3c96a'), 'grove': ('#13271f', '#d8ec7a'), 'marquee': ('#3a111c', '#f2b33d')}
btns = ''.join(f'<button type="button" class="skin" data-s="{s}" aria-pressed="{str(s=="tidepool").lower()}" style="--a:{a};--b:{b}"><i></i>{T[s]["name"]}</button>' for s, (a, b) in sw.items())
html = html.replace(' <div class="phones">', f' <div class="skins"><span>Theme</span>{btns}</div>\n <div class="phones">', 1)
html += '''<script>
const root=document.documentElement;
function skin(s){root.dataset.skin=s;document.querySelectorAll('.skin').forEach(b=>b.setAttribute('aria-pressed',b.dataset.s===s));try{localStorage.setItem('skin',s)}catch(e){}}
document.querySelectorAll('.skin').forEach(b=>b.onclick=()=>skin(b.dataset.s));
let s0='tidepool';try{s0=localStorage.getItem('skin')||s0}catch(e){}skin(s0);
</script>'''
open(os.path.join(D, 'tidepool-main.html'), 'w').write(html)
print('ok')
