# Fasaha (فصاحة)

Fasaha means fluency and eloquence. It was chosen on 30 Nov 2026; the other name ideas are listed in ROADMAP.md.

Fasaha is an Android app for reading scripts you love: long narrated texts like *The Long Road
to Thinking Machines*. You keep scripts sorted by topic and highlight the sentences you love.
You can tap any uncommon or hard word to see its meaning and an example sentence. With one tap,
a word goes into **Mnemo**, your spaced-repetition app, where you learn it.

## Files

| File | What's inside |
|---|---|
| [PRODUCT.md](PRODUCT.md) | What the app does: features, screens and user flows |
| [DESIGN.md](DESIGN.md) | How it looks: Tidepool as the main design, plus OLED Tidepool and the Nocturne, Grove and Marquee themes |
| [TECH.md](TECH.md) | How it's built: stack, data model, AI and the link with Mnemo |
| [ROADMAP.md](ROADMAP.md) | Build order (phases) and the open questions |

## Decisions so far

- **Platform:** Android phone.
- **Scripts come from 3 places:** you paste them, the AI writes them from a topic, or you
  import `.txt` / `.md` files.
- **Hard words:** the AI marks words at B2 level and above, and you mark the others yourself. Each one is explained with a meaning and an example that
  fits the sentence, with a hidden Arabic translation you can open if needed.
- **Mnemo:** Fasaha is a separate app. Saved words are sent to a Mnemo "inbox" that only apps
  signed with your key can use, and Mnemo saves them as cards in its own database.
- **Look:** a dark design only (no white backgrounds). Tidepool is the default theme, and
  OLED Tidepool (pure black), Nocturne, Grove and Marquee are the other choices.

## References

- The script that started the idea: `ai_history_source.md` in the Mnemo project
  (`~/Documents/Projects/Ankii`).
- Design mock-ups: [Tidepool reader with theme switch](https://claude.ai/artifact/Usb3ymdy3dPAHCaGQ2yAuv).
  The source is `design ideas/reader-designs/tidepool-main.html`.
- The style references you picked: `design ideas/*.png`.
