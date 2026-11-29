# Design

**Rule:** the app is always dark. There's no light mode and no white backgrounds.

**Style:** taken from the designs you picked (`design ideas/*.png`): flat geometric
illustrations, big rounded cards, pill buttons, generous spacing, bold display headings and
a serif reading text.

**Mock-up:** [Tidepool reader](https://claude.ai/artifact/Usb3ymdy3dPAHCaGQ2yAuv). Its
source is `design ideas/reader-designs/tidepool-main.html`, and the theme buttons at its top
switch between the 3 themes.

## Layout (the same for all themes)

Tidepool is the main design and its layout is used everywhere. The themes change only the
colours, the fonts and the illustration.

- **Library:** a status row, then the brand and a "N words saved" pill, then the greeting
  heading, then the topic chips. Below come the big Continue card (with the illustration, the
  title and a progress bar), the script rows (a colour tile, the title and the topic), and a
  pill-shaped bottom nav.
- **Reader:** a top bar (Back, the chapter name, Aa), then the reading text. Highlights get
  a tinted background, and hard words get a dotted underline in the accent colour. The word
  sheet slides up from the bottom with rounded corners, filled with the theme's sheet colour.
- **Highlights:** 3 stat tiles, quote cards (the quote text in the reading font and the
  source in small muted text), saved-word cards in the theme's colours, and a full-width
  "Send all new words to Mnemo" button.

## Themes

Each theme is a set of colour roles. Every colour in the app comes from a role, never a
fixed value.

| Role | Tidepool (default) | Nocturne | Grove |
|---|---|---|---|
| Background | `#06222b` | `#0b1424` | `#0e1d17` |
| Screen | `#0a2e38` | `#11203a` | `#13271f` |
| Text | `#e6f7f7` | `#e9eef8` | `#eef4e8` |
| Muted text | `#8fbcc2` | `#8fa1c2` | `#9db8a6` |
| Lines | `#1d5562` | `#2c4166` | `#2d4a3d` |
| Accent | `#62e3e0` | `#f3c96a` | `#d8ec7a` |
| Text on accent | `#06222b` | `#1a1406` | `#13271f` |
| Card 1 (Continue) | `#127a8c` | `#16324a` | `#f4a582` |
| Card 2 (rows, tiles) | `#0f3a46` | `#18294a` | `#1b3328` |
| Card 3 | `#ffd166` | `#5fa8e8` | `#b8b5f0` |
| Highlight | `#62e3e0` at 20% | `#f3c96a` at 20% | `#d8ec7a` at 25% |
| Word sheet | `#62e3e0` | `#f3c96a` | `#eef4e8` |
| Success | `#ffd166` | `#7ed6a6` | `#7cc6a4` |

### Fonts (Google Fonts, bundled in the app)

| Use | Tidepool | Nocturne | Grove |
|---|---|---|---|
| Headings | Bricolage Grotesque Bold | Fraunces Medium | Gloock |
| Reading text | Merriweather | Literata | Lora |
| Interface | Manrope | DM Sans | Nunito Sans |

### Illustration on the Continue card
- **Tidepool:** layered cyan waves and a yellow sun.
- **Nocturne:** a crescent moon, stars and dark hills.
- **Grove:** pastel circles (lilac, lime and mint) on peach.

Each one is a simple vector drawing (Compose Canvas), not an image file.

## Details
- Corner radius: about 24dp on cards, full pills on buttons and chips, and 26dp on the word
  sheet.
- Reading text is about 17sp with 1.65 line height and at most about 65 characters per line.
- Motion: the word sheet slides up in about 250ms. With "Remove animations" turned on, there
  is no motion.
- Touch targets are at least 48dp, and every button has a visible focus state.

## Widgets

The mock-ups are in `design ideas/reader-designs/widgets.html`: numbers 1 (Continue
reading), 4 (Listening player), 5 (Reading streak) and 9 (Library shelf) were chosen. They
use rounded corners of about 26dp, the theme's screen colour as the background, the
illustration on Continue reading, and the accent and sun colours for numbers and progress.

## Listening

The listening player appears in 4 places. In the mock-up, the theme buttons switch all of
them between Tidepool, Nocturne and Grove. The source is
`design ideas/reader-designs/listening.html`.

1. **Media notification:** the theme's illustration as the picture, the chapter as the title,
   and the script as the subtitle. Controls: −10s (back 10 seconds), previous sentence,
   play/pause, next sentence, and sleep timer. Speed isn't in the notification; it's in the
   full player. Android draws the frame and the colours, so we provide the
   picture, the text and the buttons.
2. **Lock screen:** the same controls plus back 10 seconds, and the sentence being read is
   shown on the card. Swiping up opens the reader at that sentence.
3. **Mini player:** above the bottom nav on every screen while audio plays, with a small
   picture, the chapter, the sleep time left, play/pause, and a thin progress line. The
   sentence being read is lit in the reader with the highlight colour.
4. **Full player:** a sheet in the theme's sheet colour, with a big picture, progress shown as
   "Sentence 9 of 24", the controls, and 4 options: speed (0.8×, 1.0×, 1.2× or 1.5×), sleep
   timer (off, 10, 20 or 30 minutes, or end of chapter), voice, and what happens when the
   chapter ends.
