# Design

**Rule:** the app is always dark. There's no light mode and no white backgrounds.

**Style:** taken from the designs you picked (`design ideas/*.png`): flat geometric
illustrations, big rounded cards, pill buttons, generous spacing, bold display headings and
a serif reading text.

**Mock-up:** [Tidepool reader](https://claude.ai/artifact/Usb3ymdy3dPAHCaGQ2yAuv). Its
source is `design ideas/reader-designs/tidepool-main.html`, and the theme buttons at its top
switch between the themes.

## Layout (the same for all themes)

Tidepool is the main design and its layout is used everywhere. The themes change only the
colours, the fonts and the illustration.

**Simple and modern:** flat (no shadows), one idea per screen, and nothing on the home
screen that isn't needed to pick up reading.

- **Library:** the "Fasaha" heading with a round + button (add a script), then the topic
  chips. Below come the Continue card (the illustration in its own rounded panel at the top,
  then "Chapter N of M", the title and a thin progress bar) and the other script rows (a colour
  tile, the title, "topic · N chapters", an optional level tag, and progress). The script on
  the Continue card isn't listed again. The pill-shaped bottom nav stays in place.
- **Reader:** a short top bar (Back, "Chapter N of M", Listen, Aa), the chapter tabs, then the
  reading text. Focus mode and Bookmarks are in the Aa sheet with text size, spacing and theme.
  Highlights get a tinted background, and hard words get a dotted underline in the accent
  colour. The word sheet slides up from the bottom with rounded corners.
- **Highlights:** 3 stat tiles, quote cards (the quote text in the reading font and the
  source in small muted text), saved-word cards in the theme's colours, and a full-width
  "Send all new words to Mnemo" button.

## Themes

**OLED Tidepool** is Tidepool on pure black (`#000000`) for OLED screens: black pixels switch
off, which saves battery and is the darkest for reading in bed. Cards have no fill of their own;
thin dark-grey outlines separate them instead, and colour appears only in text, lines and
buttons. Mock-up: `design ideas/reader-designs/oled-themes.html`.

Each theme is a set of colour roles. Every colour in the app comes from a role, never a
fixed value.

| Role | Tidepool (default) | Nocturne | Grove | Marquee | OLED Tidepool |
|---|---|---|---|
| Background | `#06222b` | `#0b1424` | `#0e1d17` | `#2a0c14` | `#000000` |
| Screen | `#0a2e38` | `#11203a` | `#13271f` | `#3a111c` | `#000000` |
| Text | `#e6f7f7` | `#e9eef8` | `#eef4e8` | `#fbeee2` | `#e9e9e9` |
| Muted text | `#8fbcc2` | `#8fa1c2` | `#9db8a6` | `#d6a6a6` | `#8a8a8a` |
| Lines | `#1d5562` | `#2c4166` | `#2d4a3d` | `#6b2a3a` | `#222222` |
| Accent | `#62e3e0` | `#f3c96a` | `#d8ec7a` | `#f2b33d` | `#62e3e0` |
| Text on accent | `#06222b` | `#1a1406` | `#13271f` | `#2a0c14` | `#000000` |
| Card 1 (Continue) | `#127a8c` | `#16324a` | `#f4a582` | `#e9a33c` | `#000000` + 1px `#222222` outline |
| Card 2 (rows, tiles) | `#0f3a46` | `#18294a` | `#1b3328` | `#4a1724` | `#0b0b0b` + 1px `#1a1a1a` outline |
| Card 3 | `#ffd166` | `#5fa8e8` | `#b8b5f0` | `#e0574a` | `#ffd166` |
| Highlight | `#62e3e0` at 20% | `#f3c96a` at 20% | `#d8ec7a` at 25% | `#e0574a` at 33% | `#62e3e0` at 18% |
| Word sheet | `#62e3e0` | `#f3c96a` | `#eef4e8` | `#fbeee2` | `#0f0f0f` + 1px `#2a2a2a` outline |
| Success | `#ffd166` | `#7ed6a6` | `#7cc6a4` | `#4f9a6a` | `#ffd166` |

### Fonts (Google Fonts, bundled in the app)

| Use | Tidepool | Nocturne | Grove | Marquee | OLED Tidepool |
|---|---|---|---|
| Headings | Bricolage Grotesque Bold | Fraunces Medium | Gloock | Playfair Display Bold (italic on the Continue card) | Bricolage Grotesque Bold |
| Reading text | Merriweather | Literata | Lora | Source Serif 4 | Merriweather |
| Interface | Manrope | DM Sans | Nunito Sans | Outfit | Manrope |

### Illustration on the Continue card
- **Tidepool:** layered cyan waves and a yellow sun.
- **Nocturne:** a crescent moon, stars and dark hills.
- **OLED Tidepool:** the Tidepool waves and sun drawn as thin glowing cyan and yellow lines on pure black, with no filled shapes.
- **Marquee:** a gold cinema poster with a big red sun, a dark circle and a cream beam of light.
- **Grove:** pastel circles (lilac, lime and mint) on peach.

Each one is a simple vector drawing (Compose Canvas), not an image file.

## Details
- Corner radius: about 24dp on cards, full pills on buttons and chips, and 26dp on the word
  sheet.
- Reading text is about 17sp with 1.65 line height and at most about 65 characters per line.
- Motion: short and eased (about 250ms). Tabs cross-fade under a fixed bottom nav, whose
  selected pill grows smoothly; opening a screen slides it in from the right and Back slides it
  out; changing chapter fades the text; the word sheet slides up.
- Settings shows the themes as colour swatches (screen colour, accent and sun), not a list.
- Every font in the tables above is bundled (static Google Fonts files in
  `composeResources/font`).
- Touch targets are at least 48dp, and every button has a visible focus state.

## App icon

Chosen: **Highlighted line** (number 5) on the **dark teal** background of icon number 2,
`#0a2e38` (the Tidepool screen colour): lines of
text with one highlighted in cyan `#62e3e0`, and a small yellow `#ffd166` sun. Built as an
Android adaptive icon (background layer and foreground layer), plus a one-colour version for
Android's themed icons. Source: `design ideas/reader-designs/icons.html` (number 16).

## Widgets

The mock-ups are in `design ideas/reader-designs/widgets.html`: numbers 1 (Continue
reading), 4 (Listening player), 5 (Reading streak) and 9 (Library shelf) were chosen. They
use rounded corners of about 26dp, the theme's screen colour as the background, the
illustration on Continue reading, and the accent and sun colours for numbers and progress.

## Listening

The listening player appears in 4 places. In the mock-up, the theme buttons switch all of
them between Tidepool, Nocturne, Grove and Marquee (OLED Tidepool follows the same layout). The source is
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
