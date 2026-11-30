import os
from gen import THEMES, page, D
T = {t['slug']: t for t in THEMES}

def tok(bg, screen, frame, ink, mute, line, chip, acc, onacc, card1, oncard1, card2, card3, oncard3, hl, onhl, sheet, onsheet, ok, w, fd, fr, fb):
    return (f'--bg:{bg};--screen:{screen};--frame:{frame};--ink:{ink};--mute:{mute};--line:{line};--chipbg:{chip};'
            f'--acc:{acc};--onacc:{onacc};--focus:{acc};--card1:{card1};--oncard1:{oncard1};--card2:{card2};--card3:{card3};--oncard3:{oncard3};'
            f'--hl:{hl};--onhl:{onhl};--sheet:{sheet};--onsheet:{onsheet};--ok:{ok};--disp-w:{w};--f-disp:{fd};--f-read:{fr};--f-body:{fb}')

NEW = [
 dict(slug='spotlight', name='Spotlight', src='Stage', sw=('#170f33', '#ff4f9a'),
  why='Loud concert-poster energy: deep violet, hot pink and lemon with tall condensed headings.',
  fonts=T['spotlight']['fonts'], tokens=T['spotlight']['tokens'], art=T['spotlight']['art'], extra='h2{font-size:2.5rem}'),
 dict(slug='vibe', name='Vibe', src='Vibe', sw=('#140f2e', '#9b7bff'),
  why='Deep indigo with playful candy blocks of purple, pink, mint and yellow. Fun for evening reading.',
  fonts='family=Unbounded:wght@600&family=Literata:ital,wght@0,400;1,400&family=Plus+Jakarta+Sans:wght@400;600',
  tokens=tok('#0d0a22', '#140f2e', '#221a4a', '#f1edff', '#a99fd6', '#342a6b', '#251c55', '#9b7bff', '#0d0a22', '#9b7bff', '#0d0a22', '#1f1844', '#ff7eb6', '#0d0a22', '#4fe0c033', '#c8fff1', '#4fe0c0', '#0d0a22', '#ffd84d', 600, '"Unbounded",system-ui,sans-serif', '"Literata",Georgia,serif', '"Plus Jakarta Sans",system-ui,sans-serif'),
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#9b7bff"/><rect x="150" y="20" width="70" height="70" rx="16" fill="#ff7eb6"/><rect x="230" y="20" width="60" height="110" rx="16" fill="#ffd84d"/><rect x="150" y="100" width="70" height="80" rx="16" fill="#4fe0c0"/></svg>', extra='h2{font-size:1.6rem}'),
 dict(slug='ember', name='Ember', src='Muse and Rise', sw=('#22110b', '#ff7a45'),
  why='A warm sunrise: dark cocoa with orange, coral and a golden sun. Cosy and warm on the eyes.',
  fonts='family=DM+Serif+Display:ital@0;1&family=Crimson+Pro:ital,wght@0,400;1,400&family=Figtree:wght@400;600',
  tokens=tok('#170b07', '#22110b', '#341b12', '#fbe9dc', '#cfa48d', '#4d2a1c', '#3a2016', '#ff7a45', '#1c0d07', '#ff7a45', '#1c0d07', '#2e1810', '#ffc94d', '#1c0d07', '#ff7a4540', '#ffd9c7', '#fbe9dc', '#22110b', '#8fcf8a', 400, '"DM Serif Display",Georgia,serif', '"Crimson Pro",Georgia,serif', '"Figtree",system-ui,sans-serif'),
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#ff7a45"/><circle cx="210" cy="120" r="70" fill="#ffc94d"/><path d="M0 140 H300 V200 H0Z" fill="#c4452a"/><path d="M0 165 H300 V200 H0Z" fill="#7a2614"/></svg>', extra='.reader{font-size:1.1rem}'),
 dict(slug='fjord', name='Fjord', src='Fjord', sw=('#141c24', '#a9c7dd'),
  why='Calm Nordic slate with icy blue and snowy mountains. Quiet and focused, the most restful one.',
  fonts='family=Young+Serif&family=Source+Serif+4:ital,wght@0,400;1,400&family=Inter+Tight:wght@400;600',
  tokens=tok('#0e141a', '#141c24', '#1f2a35', '#e8eef3', '#93a6b6', '#2c3b48', '#1f2b37', '#a9c7dd', '#0e141a', '#3d5a72', '#e8eef3', '#1a2530', '#e9b872', '#0e141a', '#a9c7dd30', '#dcebf5', '#a9c7dd', '#0e141a', '#9fd3b4', 400, '"Young Serif",Georgia,serif', '"Source Serif 4",Georgia,serif', '"Inter Tight",system-ui,sans-serif'),
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#3d5a72"/><circle cx="235" cy="45" r="16" fill="#e9b872"/><path d="M60 150 L140 50 L220 150Z" fill="#1f2d3b"/><path d="M140 150 L210 75 L290 150Z" fill="#2c4256"/><path d="M118 77 L140 50 L162 77 L150 72 L140 82 L130 72Z" fill="#e8eef3"/><rect y="150" width="300" height="50" fill="#a9c7dd"/></svg>'),
 dict(slug='gallery', name='Gallery', src='Frame and Palette', sw=('#1b1816', '#e07a5f'),
  why='An art gallery at night: warm charcoal with terracotta, sage and lilac tiles, like framed paintings.',
  fonts='family=Instrument+Serif:ital@0;1&family=Newsreader:ital,wght@0,400;1,400&family=Work+Sans:wght@400;600',
  tokens=tok('#141210', '#1b1816', '#2a2522', '#f3ece6', '#b3a79c', '#3b342f', '#2b2522', '#e07a5f', '#141210', '#81b29a', '#141210', '#25201d', '#b8a1d9', '#141210', '#e07a5f38', '#ffd9cc', '#f3ece6', '#1b1816', '#81b29a', 400, '"Instrument Serif",Georgia,serif', '"Newsreader",Georgia,serif', '"Work Sans",system-ui,sans-serif'),
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#81b29a"/><rect x="150" y="18" width="62" height="78" rx="6" fill="#e07a5f"/><circle cx="181" cy="57" r="18" fill="#f2cc8f"/><rect x="222" y="18" width="62" height="78" rx="6" fill="#b8a1d9"/><path d="M232 80 Q253 40 274 80Z" fill="#3d405b"/><rect x="150" y="106" width="134" height="40" rx="6" fill="#3d405b"/><path d="M160 136 Q190 112 220 136 T280 136" fill="none" stroke="#f2cc8f" stroke-width="5"/></svg>', extra='h2{font-size:2.3rem}'),
]

def build(NEW, out, title, h1):
    fonts = '&'.join(n['fonts'] for n in NEW)
    skin_css = '\n'.join(f'html[data-skin="{n["slug"]}"]{{{n["tokens"]}}}' for n in NEW)
    skin_css += '\n.art{display:none}' + ''.join(f'\nhtml[data-skin="{n["slug"]}"] .art-{n["slug"]}{{display:block}}' for n in NEW)
    skin_css += ''.join('\n' + ' '.join(f'html[data-skin="{n["slug"]}"] {r}' for r in [n['extra']]) for n in NEW if n.get('extra'))
    skin_css += '''
    .skins{display:flex;flex-wrap:wrap;gap:10px;align-items:center;margin:-16px 0 14px}
    .skins span{color:var(--mute);font-size:.9rem}
    .skin{display:flex;align-items:center;gap:8px;border:1px solid var(--line);background:var(--card2);color:var(--ink);border-radius:99px;padding:6px 14px 6px 6px;font:inherit;font-size:.9rem;cursor:pointer}
    .skin i{width:24px;height:24px;border-radius:50%;background:linear-gradient(135deg,var(--a) 50%,var(--b) 50%)}
    .skin[aria-pressed="true"]{border-color:var(--acc);box-shadow:0 0 0 2px var(--acc)}
    .skin:focus-visible{outline:2px solid var(--focus);outline-offset:2px}
    .why{margin:0 0 30px;color:var(--mute);max-width:70ch}
    .why b{color:var(--ink)}
    '''
    main = dict(T['tidepool'])
    main.update(name='New themes', fonts=fonts, tokens=NEW[0]['tokens'],
                art=''.join(n['art'].replace('class="art"', f'class="art art-{n["slug"]}"') for n in NEW),
                extra=skin_css, concept='five more dark themes from the saved style photos, on the Tidepool layout',
                pitch='Five more dark themes, each taken from your saved style photos and shown on the Tidepool layout.')
    html = page(main).replace('<title>New themes reader</title>', '<title>Fasaha new themes</title>')
    btns = ''.join(f'<button type="button" class="skin" data-s="{n["slug"]}" aria-pressed="{str(i==0).lower()}" style="--a:{n["sw"][0]};--b:{n["sw"][1]}"><i></i>{i+1}. {n["name"]}</button>' for i, n in enumerate(NEW))
    html = html.replace(' <div class="phones">', f' <div class="skins"><span>Theme</span>{btns}</div>\n <p class="why" id="why"></p>\n <div class="phones">', 1)
    import json
    info = {n['slug']: f'<b>{n["name"]}</b>, from your {n["src"]} photo. {n["why"]}' for n in NEW}
    html += '''<script>
    const INFO=%s;const root=document.documentElement;
    function skin(s){root.dataset.skin=s;document.getElementById('why').innerHTML=INFO[s];document.querySelectorAll('.skin').forEach(b=>b.setAttribute('aria-pressed',b.dataset.s===s))}
    document.querySelectorAll('.skin').forEach(b=>b.onclick=()=>skin(b.dataset.s));skin('%s');
    </script>''' % (json.dumps(info, ensure_ascii=False), NEW[0]['slug'])
    open(os.path.join(D, out), 'w').write(html.replace('<span class="brand">New themes</span>','<span class="brand">Fasaha</span>').replace('<h1>New themes</h1>',f'<h1>{h1}</h1>').replace('<title>Fasaha new themes</title>',f'<title>{title}</title>'))


if __name__ == '__main__':
    build(NEW, 'new-themes.html', 'Fasaha new themes', 'Five more themes')
