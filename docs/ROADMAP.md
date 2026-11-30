# Roadmap

## Phase 1: Read
- In-app updates from GitHub Releases, and `scripts/release.sh` (set up first, so every
  later version arrives as an update)
- Project setup (copied from Mnemo), the 5 themes, and the theme setting
- Topics and the library screen
- Paste and file import, chapter splitting and cue removal
- Reader with chapter tabs, text size, and remembered position
- Highlights with notes, and the Highlights screen
- The AI history script preloaded as the first script

## Phase 2: Words
- AI key in Settings
- Hard-word marking per chapter (B2 and above) and "Mark as hard word" by long-press
- Word sheet with meaning, example, IPA and text-to-speech, the hidden عربي button, and the cache
- Long-press on any word to explain it
- Words screen
- I know this word (known words list), "Seen it before", the softer underline for words already in Mnemo
- Phrases: Save phrase, and AI marking of idioms
- Chapter summaries
- Explain sentence; word family, synonyms and collocations on the word sheet
- Reading level and "new words for you"; focus mode; bookmarks; daily sentence
- Widgets: Continue reading and Library shelf
- Offline queue for AI calls

## Phase 3: Mnemo
- Mnemo inbox `ContentProvider` (a change in the Ankii project)
- Add to Mnemo, send all, duplicate check, and the "Added" state

## Phase 4: AI writing
- Write with AI (topic, style and length), streamed into the editor, then split and marked
- Style presets (4 built in, plus your own)

## Phase 5: Learn more
- Listen, with sentence highlighting, background playback, the media notification,
  lock-screen controls and the sleep timer
- Re-read with your words (learned colour)
- Quick check after a chapter
- Widgets: Listening player and Reading streak
- Make a card from a highlight
- Write with your words (weekly practice)
- Reading stats and streak (plus the Mnemo inbox `status` path)

## Phase 6: Polish
- Search, JSON backup, empty states, and on-device tests

## Phase 7: Sync
- Optional Firebase sync with Google sign-in, in Mnemo's Firebase project
- The library, highlights, words, stats and the saved place, merged across devices

## Open questions
1. ~~**Name**~~: decided. The app is called **Fasaha** (فصاحة).
2. ~~**Mnemo link**~~: decided. Fasaha is a separate app, and words go to Mnemo through the
   Mnemo inbox (see TECH.md).
3. ~~**Deck in Mnemo**~~: decided. One deck named after the app, with a sub-deck per topic.
4. ~~**Arabic**~~: decided. A hidden عربي button on the word sheet.
5. ~~**Hard-word level**~~: decided. The AI marks B2 and above, and you mark the rest yourself.

## Name ideas (for the record)

| Name | Arabic | Meaning | Why it fits |
|---|---|---|---|
| Bayan | بيان | Eloquence, clear and beautiful speech | The app is about well-written scripts and understanding them clearly |
| Midad | مداد | Ink | Reading and writing, and it pairs nicely with Mnemo |
| Sutoor | سطور | Lines (of text) | You read lines and keep the ones you love |
| Ma3na | معنى | Meaning | Tapping a word shows its meaning |
| Diwan | ديوان | A collection of writing | A library of scripts sorted by topic |
| **Fasaha** (chosen) | فصاحة | Fluency and eloquence | The goal: richer, more fluent English |

The chosen name is Fasaha.
