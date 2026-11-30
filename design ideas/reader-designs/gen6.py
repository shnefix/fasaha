from gen5 import tok, build

NEW = [
 dict(slug='orbit', name='Orbit', src='Orbit', sw=('#1a1033', '#b9a6ff'),
  why='Deep plum night with lavender orbit rings and little coloured planets. Dreamy and soft.',
  fonts='family=Syne:wght@700&family=Lora:ital,wght@0,400;1,400&family=Outfit:wght@400;600',
  tokens=tok('#120a24', '#1a1033', '#281a4a', '#f2ecff', '#ab9fd0', '#3a2a66', '#2a1d52', '#b9a6ff', '#120a24', '#2a1d52', '#f2ecff', '#221644', '#ff8fb1', '#120a24', '#b9a6ff33', '#e6deff', '#b9a6ff', '#120a24', '#7ee0c3', 700, '"Syne",system-ui,sans-serif', '"Lora",Georgia,serif', '"Outfit",system-ui,sans-serif'),
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#2a1d52"/><ellipse cx="210" cy="80" rx="80" ry="34" fill="none" stroke="#b9a6ff" stroke-width="3" opacity=".6"/><ellipse cx="210" cy="80" rx="50" ry="20" fill="none" stroke="#b9a6ff" stroke-width="3" opacity=".6"/><circle cx="210" cy="80" r="18" fill="#120a24" stroke="#b9a6ff" stroke-width="3"/><circle cx="160" cy="62" r="7" fill="#ff8fb1"/><circle cx="284" cy="86" r="8" fill="#ffd84d"/><circle cx="246" cy="98" r="6" fill="#7ee0c3"/></svg>'),
 dict(slug='beacon', name='Beacon', src='Beacon', sw=('#151311', '#ff6b2c'),
  why='Almost black with a bright signal orange and cream, and big bold numbers. Strong and clear.',
  fonts='family=Archivo:wght@800&family=Source+Serif+4:ital,wght@0,400;1,400&family=Archivo:wght@400;600',
  tokens=tok('#0e0d0c', '#151311', '#24201c', '#f7efe4', '#b2a597', '#332d27', '#26211d', '#ff6b2c', '#0e0d0c', '#ff6b2c', '#0e0d0c', '#1e1b18', '#f7efe4', '#0e0d0c', '#ff6b2c3d', '#ffd8c4', '#f7efe4', '#151311', '#ffb547', 800, '"Archivo",system-ui,sans-serif', '"Source Serif 4",Georgia,serif', '"Archivo",system-ui,sans-serif'),
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#ff6b2c"/><rect x="160" y="22" width="120" height="96" rx="14" fill="#f7efe4"/><g fill="#0e0d0c"><rect x="176" y="40" width="22" height="30" rx="4"/><rect x="208" y="40" width="22" height="30" rx="4"/><rect x="240" y="40" width="22" height="30" rx="4"/></g><g fill="#0e0d0c"><rect x="176" y="84" width="3" height="20"/><rect x="183" y="84" width="6" height="20"/><rect x="193" y="84" width="2" height="20"/><rect x="199" y="84" width="5" height="20"/><rect x="208" y="84" width="3" height="20"/><rect x="215" y="84" width="7" height="20"/><rect x="226" y="84" width="2" height="20"/><rect x="232" y="84" width="4" height="20"/><rect x="240" y="84" width="6" height="20"/><rect x="250" y="84" width="2" height="20"/><rect x="256" y="84" width="6" height="20"/></g></svg>', extra='h2{text-transform:none;letter-spacing:-.02em}'),
 dict(slug='tempo', name='Tempo', src='Tempo', sw=('#0e1630', '#ffe14d'),
  why='Midnight navy with a bright yellow path and mint numbers, like a running app. Energetic.',
  fonts='family=Space+Grotesk:wght@700&family=Merriweather:ital,wght@0,400;1,400&family=Space+Grotesk:wght@400;500',
  tokens=tok('#090f22', '#0e1630', '#18234a', '#eef2ff', '#97a3c9', '#26335f', '#1a2550', '#ffe14d', '#090f22', '#18234a', '#eef2ff', '#141e40', '#7ef0c8', '#090f22', '#ffe14d2e', '#fff4b8', '#ffe14d', '#090f22', '#7ef0c8', 700, '"Space Grotesk",system-ui,sans-serif', '"Merriweather",Georgia,serif', '"Space Grotesk",system-ui,sans-serif'),
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#18234a"/><path d="M150 120 C180 40 210 40 230 90 S280 130 300 50" fill="none" stroke="#ffe14d" stroke-width="7" stroke-linecap="round"/><circle cx="262" cy="104" r="9" fill="#7ef0c8"/><circle cx="150" cy="120" r="7" fill="#eef2ff"/></svg>'),
 dict(slug='atlas', name='Atlas', src='Atlas', sw=('#0f1d1c', '#ff5a4e'),
  why='A night map: dark sea green with sandy land and a red route line. Reading as a journey.',
  fonts='family=Libre+Caslon+Display&family=Libre+Caslon+Text:ital@0;1&family=Karla:wght@400;600',
  tokens=tok('#0a1514', '#0f1d1c', '#1b2e2c', '#eef3e9', '#9fb5ad', '#28413d', '#1b302d', '#ff5a4e', '#0a1514', '#9cc3d5', '#0a1514', '#162825', '#e6d8b0', '#0a1514', '#ff5a4e33', '#ffd3cf', '#e6d8b0', '#0f1d1c', '#8fd19e', 400, '"Libre Caslon Display",Georgia,serif', '"Libre Caslon Text",Georgia,serif', '"Karla",system-ui,sans-serif'),
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#9cc3d5"/><path d="M140 0 H300 V90 Q250 120 200 80 T140 70Z" fill="#e6d8b0"/><circle cx="150" cy="170" r="60" fill="#b9d8a8"/><path d="M175 150 C200 120 220 120 240 80 S270 40 280 30" fill="none" stroke="#ff5a4e" stroke-width="5" stroke-dasharray="2 10" stroke-linecap="round"/><circle cx="175" cy="150" r="8" fill="#0a1514"/><circle cx="280" cy="30" r="9" fill="#fff" stroke="#0a1514" stroke-width="3"/></svg>'),
 dict(slug='study', name='Study', src='Lumen', sw=('#1a1a12', '#e0b44c'),
  why='An old library at night: dark olive, mustard and brick-red book spines. Bookish and warm.',
  fonts='family=Cormorant+Garamond:wght@600&family=EB+Garamond:ital,wght@0,400;1,400&family=Albert+Sans:wght@400;600',
  tokens=tok('#121209', '#1a1a12', '#29291c', '#f2eedf', '#b0ab92', '#36362a', '#26261b', '#e0b44c', '#121209', '#b5523b', '#f2eedf', '#212118', '#6f8f5a', '#f2eedf', '#e0b44c30', '#f6e3b0', '#e0b44c', '#121209', '#8fb57a', 600, '"Cormorant Garamond",Georgia,serif', '"EB Garamond",Georgia,serif', '"Albert Sans",system-ui,sans-serif'),
  art='<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#2f2f22"/><rect x="150" y="150" width="150" height="10" fill="#e0b44c"/><rect x="160" y="60" width="22" height="90" rx="3" fill="#b5523b"/><rect x="186" y="44" width="18" height="106" rx="3" fill="#e0b44c"/><rect x="208" y="70" width="26" height="80" rx="3" fill="#6f8f5a"/><rect x="238" y="52" width="16" height="98" rx="3" fill="#f2eedf"/><rect x="258" y="80" width="30" height="70" rx="3" fill="#b5523b" transform="rotate(8 273 150)"/></svg>', extra='h2{font-size:2.3rem}.reader{font-size:1.1rem}'),
]

build(NEW, 'more-themes.html', 'Fasaha more themes', 'Five more themes')
print('ok')
