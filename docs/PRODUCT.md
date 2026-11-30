# Product

## The idea

You read a script and were impressed by how it was written. You don't want to turn it into
flashcards, but you do want to read it again, enjoy it, keep the best lines, and learn the
rich words in it. Fasaha is a quiet reading place for that, and Mnemo is where the words get
learned.

## Who it's for

One reader (you) who is learning English through texts you enjoy. You read on your phone,
often in the evening, so the app is always dark.

## Core features

### 1. Library sorted by topic
- Every script belongs to one topic, such as History of tech, Science, Psychology, Space,
  Business or Philosophy.
- You can create, rename, recolour and delete topics.
- The library shows a row of topic chips at the top (tap one to filter). Below it is a
  "Continue reading" card for the last script you opened, with a progress bar, and then the
  list of scripts.
- Each script shows its title, topic, number of chapters and reading progress.
- You can search by title and text.

### 2. Adding scripts
There are 3 ways:
1. **Paste.** You paste the text, then pick a title and a topic.
2. **AI writes it.** You give a topic and options (length, style such as "dramatic cinematic
   narrator", level), and the AI writes a full script with chapters, like the AI history one.
3. **Import a file.** You load a `.txt` or `.md` file.

Each way leads to the same steps:
- The app splits the script into **chapters**, using lines like `CHAPTER 1: THE DREAM`,
  markdown headings, or `----` separators. You can fix the split by hand.
- It removes stage notes such as `[NARRATOR]` and visual cues from the reading view (they're
  kept in the source).
- The AI scans the text and marks the **hard words** (see 4).

### 3. Reader
- Comfortable reading: a serif font, adjustable text size and line spacing, and one chapter
  at a time with chapter tabs.
- The reader remembers where you stopped, down to the paragraph.
- **Highlight:** select text and choose "Highlight". Highlights show in the theme's highlight
  colour, and you can add a short note to one. Tap a highlight to remove it or edit the note.
- **Hard words** have a dotted underline.

### 4. Tap a word
- Tapping an underlined word, or long-pressing any word, opens a **bottom sheet** with:
  - the word and its part of speech (noun, verb…)
  - pronunciation (IPA), with a play button that uses Android text-to-speech
  - a simple meaning that fits **this sentence** (not every meaning of the word)
  - one new example sentence
  - the original sentence from the script
  - a small **عربي** button. The Arabic translation stays hidden until you tap it, so you
    always try the English meaning first. Tapping it shows the Arabic meaning of the word in
    this sentence, and tapping again hides it.
  - the buttons **Add to Mnemo** and **Close**
- Once a word is added, the button shows "Added to Mnemo", and the word stays marked in the
  text.
- Explanations are cached, so a word never costs a second AI call.
- **Which words are marked:** the AI marks only words at **B2 level and above**. You mark
  the rest yourself: long-press any word and choose **Mark as hard word**. It gets the same
  dotted underline and the same sheet, and it stays marked. You can also unmark any word.

### 5. Highlights and words
- This screen has counts at the top: highlights, saved words and scripts.
- Below that is a list of highlighted quotes, each with its script and chapter. You can
  filter it by topic.
- It also lists saved words, each showing whether it's been sent to Mnemo yet.
- A button sends all new words to Mnemo at once.

### 6. Link with Mnemo
- **Add to Mnemo** creates a vocab card in Mnemo.
  The card has the word, its meaning, the example, the original sentence and a link back to
  the script. Cards go into a Mnemo deck named after the app, with one sub-deck per topic,
  for example `Fasaha::History of tech` (see "Deck in Mnemo" in TECH.md).
- Words already in Mnemo are recognised, so there are no duplicates.

### 7. Smarter word marking (version 1)
- **I know this word:** tap it on the word sheet (or long-press a marked word) to remove the
  underline everywhere, in this script and in every future one. The list is in Settings, and
  you can undo it there.
- **Seen it before:** the word sheet shows "You met this word in N scripts", with each
  sentence and its script. Tapping one opens that place in the reader.
- **Already in Mnemo:** words you have saved get a softer, solid underline, so you can tell
  them apart from new hard words.

### 8. Chapter summary (version 1)
- An optional 2-line summary at the top of each chapter, made by the AI. It's folded by
  default and you tap it to open. It can be turned off in Settings.

### 9. Listen (later)
- A play button reads the chapter aloud with Android text-to-speech, and the current
  sentence lights up. You can change the speed and pause, and tapping a sentence starts
  reading from there.
- **It keeps playing in the background**: with the screen off, when you leave the app, or
  when you open another app. It stops only when you press pause, close the notification, or
  reach the end of the script (or the sleep timer ends).
- When the chapter ends, it moves on to the next chapter by itself.
- While playing, there's a **media notification** and **lock-screen controls**, plus a mini
  player inside the app. The notification buttons are −10s, previous sentence,
  play/pause, next sentence and sleep timer. See "Listening" in DESIGN.md.
- Headphones: the play/pause button on headphones or earbuds works. Unplugging headphones
  or disconnecting Bluetooth pauses it.
- A phone call or another app playing sound pauses it, and it resumes after a call.
- **Sleep timer**: 10, 20 or 30 minutes, or "end of chapter".

### 10. Learn from highlights (later)
- On a highlight, **Make a card** asks the AI for a Mnemo card. You choose a
  fill-in-the-blank on the strong word, or "Say this idea in your own words". The card goes
  to the same `Fasaha::<topic>` deck with the tag `from-highlight`.

### 11. Write with your words (later)
- Once a week, a card on the Library screen suggests 3 recently saved words. You write a
  sentence with each one, and the AI corrects it gently (whether the word is used right,
  plus one better version). Your sentences are kept on the word's page.

### 12. Reading stats (later)
- Minutes read, words read, new words per week, a reading streak, and how many saved words
  Mnemo counts as learned (read from Mnemo's inbox reply, see TECH.md).

### 13. Phrases (version 1, with words)
- Select a few words and choose **Save phrase**, for example "ran headlong into" or
  "carried the seeds of its own downfall". A phrase gets the same sheet (meaning, example,
  عربي) and goes to Mnemo like a word. The AI also marks idioms and strong phrases it
  finds, at the same B2+ level.

### 14. Reading level (version 1)
- Each script has a small level tag (B1, B2, C1 or C2) and "N new words for you". N counts
  the hard words that aren't in your known words or in Mnemo yet.
- The library can sort and filter by level, so you can choose an easy or a challenging read.

### 15. Focus mode (version 1)
- One tap hides the top bar, tabs and nav. Only the text stays, and the paragraphs above
  and below the current one are dimmed. Tap the edge of the screen to leave it.

### 16. Bookmarks (version 1)
- Tap the margin next to any paragraph to drop a small bookmark, separate from highlights.
  The reader's menu lists the bookmarks in the script, and there's a "Bookmarks" filter in
  Highlights.

### 17. Saved place across devices (later, with sync)
- With the optional sync turned on, the last chapter and paragraph are synced. Opening the
  script on another device (a tablet, or a desktop version later) starts at the same place.

### 18. Explain this sentence (version 1)
- Long-press a sentence and choose **Explain sentence**. You get a simple rewrite in plain
  English, and its meaning in short, with the same hidden عربي button under it. Explanations
  are cached.

### 19. Richer word sheet (version 1)
The word sheet gets 3 more sections, folded under the example:
- **Word family:** related forms, for example intoxicate, intoxicating, intoxication.
- **Synonyms and opposites:** 2 or 3 simple synonyms, 1 or 2 opposites, and a note on
  strength (for example "*scathing* is stronger than *critical*").
- **Collocations:** words that often go with it (*a scathing review / attack / verdict*).

All 3 sections are sent to Mnemo with the card, on its back.

### 20. Re-read with your words (later)
- Saved words that Mnemo counts as **learned** (mature) are shown in a "learned" colour in
  every script. Opening an old script shows your progress in the text itself.

### 21. Quick check after a chapter (later)
- At the end of a chapter, an optional check: 3 short questions about its ideas, and a
  match game for its new words. It has a Skip button and is never forced.

### 22. Daily sentence (version 1)
- Each day, one sentence from your highlights is shown at the top of the Library, with its
  script. Tap it to open that place.

### 23. Style presets for AI scripts (with "Write with AI")
- Built-in styles: Dramatic narrator, Documentary, Story for a podcast, and Simple English B1.
- You can save your own style (tone, length, level, chapters) and reuse it.

### 24. Offline (version 1)
- Everything works without internet: reading, highlights, listening, saved words and
  explanations already fetched. Only new AI calls need the internet. Words you add to Mnemo
  offline still go through, because Mnemo is on the same phone.
- Hard words you tap while offline are queued, and their explanations are fetched once
  you're back online.

### 25. In-app updates (version 1, very important)
- When you publish a new version, the app finds it by itself: it checks when it opens (at
  most once a day), and Settings has a **Check for updates** button.
- A card shows "Fasaha 1.4 is ready", with what's new in it. **Update** downloads it and
  installs it **over the current app**. You never uninstall, and nothing is lost: scripts,
  highlights, words, settings and your reading place all stay.
- Android always shows one "Install" confirmation for apps outside the Play Store. That
  tap can't be skipped. The first time, Android also asks you to allow "Install unknown
  apps" for Fasaha (once only).
- After the update, the app shows "What's new" once.
- If the download fails or is cut off, nothing changes, and you can try again.

### 26. Home-screen widgets
Four widgets, each in a small (2×2) and a medium (4×2) size:
- **Continue reading** (version 1): the current script on the theme's picture, with its
  chapter and a progress bar. Tapping it opens the reader where you stopped. The medium
  size adds a **Read** button.
- **Listening player** (with Listen, phase 5): play/pause and −10s. The medium size adds
  the chapter name, next sentence and a progress line. It changes as playback changes.
- **Reading streak** (with stats, phase 5): days in a row. The medium size adds a bar chart
  of minutes read each day this week.
- **Library shelf** (version 1): your last 3 or 4 scripts as colour tiles with progress. The
  small size has a + tile to add a script.

**Widgets always match the app's design.** When you change the theme in Settings (Tidepool,
Nocturne, Grove, Marquee or OLED Tidepool), every widget on the home screen changes right away: colours, fonts and the
picture. The same happens when a new app version changes the design.

## Screens

1. **Library**: topic chips, the Continue reading card, the script list, and the bottom nav
   (Library, Highlights, Words).
2. **Add script**: Paste, Write with AI, or Import, followed by a review of the chapter
   split.
3. **Reader**: chapter tabs, the text, the highlight action, the word sheet and the Aa
   settings.
4. **Highlights**: quotes by topic.
5. **Words**: saved words and phrases, their Mnemo state, "seen in N scripts" and the send button. Opening a word shows its page with all its sentences and your practice sentences.
6. **Settings**: theme (Tidepool, OLED Tidepool, Nocturne, Grove or Marquee), text size, AI key, chapter summaries
   on or off, reading voice and speed, the "known words" list, and backup.
7. **Stats** (later): reading time, words and the streak.

## Main flows

- **Read and learn:** Library → open a script → read → tap "unbridled" → read the sheet →
  Add to Mnemo → keep reading.
- **Keep a line:** select a sentence → Highlight → it shows up in Highlights.
- **New script by AI:** + → Write with AI → topic "The history of the internet", style
  "dramatic narrator" → the script is written, split into chapters and its words marked →
  it appears in the library.

## Not in the first version

Sharing, multiple users, an iPhone app, audio narration of whole scripts, and social
features.
