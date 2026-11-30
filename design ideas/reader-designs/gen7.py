from gen5 import tok, build

F = 'family=Bricolage+Grotesque:opsz,wght@12..96,700&family=Merriweather:ital,wght@0,400;1,400&family=Manrope:wght@400;600'
FD, FR, FB = '"Bricolage Grotesque",system-ui,sans-serif', '"Merriweather",Georgia,serif', '"Manrope",system-ui,sans-serif'

def oled(slug, name, acc, acc2, why, wave1, wave2):
    return dict(slug=slug, name=name, src='Mnemo’s OLED dark', sw=('#000000', acc), why=why, fonts=F,
      # pure black screen; cards are only a hair above black so lit pixels stay few
      tokens=tok('#000000', '#000000', '#1c1c1c', '#e9e9e9', '#8a8a8a', '#222222', '#0f0f0f', acc, '#000000', '#000000', '#e9e9e9', '#0b0b0b', acc2, '#000000', acc + '2e', '#ffffff', '#0f0f0f', '#e9e9e9', acc2, 700, FD, FR, FB),
      art=f'<svg class="art" viewBox="0 0 300 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="300" height="200" fill="#000"/><path d="M0 120 Q50 95 100 120 T200 120 T300 120" fill="none" stroke="{wave1}" stroke-width="3"/><path d="M0 145 Q50 125 100 145 T200 145 T300 145" fill="none" stroke="{wave2}" stroke-width="3" opacity=".6"/><circle cx="245" cy="50" r="16" fill="none" stroke="{acc2}" stroke-width="3"/></svg>',
      extra='.phone{box-shadow:0 0 0 2px #222}.hero{box-shadow:inset 0 0 0 1px #222}.row,.stat,.quote,.nav{box-shadow:inset 0 0 0 1px #1a1a1a}.sheet{box-shadow:0 0 0 1px #2a2a2a}.wcard{box-shadow:inset 0 0 0 1px #222}')

NEW = [
 oled('oled-cyan', 'OLED Tidepool', '#62e3e0', '#ffd166', 'Pure black with Tidepool’s cyan and yellow only as thin lines and text. The black parts of the screen are switched off, so it saves battery and is the darkest in bed.', '#62e3e0', '#2aa7b5'),
 oled('oled-gold', 'OLED Gold', '#f3c96a', '#e9e9e9', 'Pure black with warm gold, like Nocturne without the blue. Softer on the eyes at night than cyan.', '#f3c96a', '#8a7440'),
 oled('oled-mono', 'OLED Mono', '#e9e9e9', '#9a9a9a', 'Pure black, white and greys only. No colour at all, the calmest and most minimal.', '#e9e9e9', '#555555'),
]

build(NEW, 'oled-themes.html', 'Fasaha OLED', 'OLED black')
print('ok')
