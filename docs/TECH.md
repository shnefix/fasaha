# Technical plan

## Stack

The app uses the same stack as Mnemo, so code and know-how carry over:
- Kotlin with Jetpack Compose (Compose Multiplatform like Mnemo, so a desktop build stays
  possible)
- SQLDelight with SQLite, local-first
- Ktor client for the AI calls
- A Gradle and Makefile setup copied from Mnemo (`make phone`, `make test`)

## Data model (SQLDelight)

```
topic(id, name, color, sort, created_at)
script(id, topic_id, title, source TEXT,          -- source: paste | ai | file
       raw_text, created_at, updated_at,
       last_chapter, last_paragraph)               -- where you stopped
chapter(id, script_id, idx, title, body)           -- body = cleaned text
highlight(id, chapter_id, start, end, text, note, created_at)
hard_word(id, chapter_id, start, end, surface, lemma,
          kind, marked_by)                          -- kind: word | phrase; marked_by: ai | me
known_word(lemma PRIMARY KEY, added_at)             -- "I know this word": never marked again
occurrence(lemma, chapter_id, start)                -- every place a saved word appears
summary(chapter_id PRIMARY KEY, text)               -- 2-line AI chapter summary
practice(id, lemma, sentence, feedback, created_at) -- "Write with your words"
reading_log(day, seconds, words_read)               -- stats and streak
bookmark(id, chapter_id, paragraph, created_at)
sentence_note(chapter_id, start, end, plain, arabic NULL)    -- "Explain sentence" cache
style_preset(id, name, prompt_json)                 -- AI writing styles
script.level, script.new_words                      -- added columns, recomputed on change
word_entry.family_json, synonyms_json, collocations_json     -- richer word sheet
word_entry(lemma PRIMARY KEY, pos, ipa, meaning, example,    -- explanation cache
           arabic NULL, created_at)                -- arabic: fetched on first tap of عربي
saved_word(id, lemma, sentence, script_id, chapter_id,
           mnemo_note_id NULL, saved_at)            -- NULL = not sent yet
```

Highlight and word positions are character offsets inside `chapter.body`. If you edit a
chapter, the offsets are re-matched by text.

## AI (Claude API)

The API key is entered in Settings and stored with Android Keystore encryption. Without a
key, the reader still works, but the AI features are hidden and a note explains why.

| Task | When | Model |
|---|---|---|
| Write a script from a topic | Add script, Write with AI | `claude-sonnet-5-5` |
| Find hard words in a chapter | after import, once per chapter | `claude-haiku-5-5` |
| Explain a word in its sentence | on first tap, then cached | `claude-haiku-5-5` |
| Arabic meaning of a word | on first tap of عربي, then cached | `claude-haiku-5-5` |
| Chapter summary (2 lines) | after import, once per chapter | `claude-haiku-5-5` |
| Card from a highlight | on Make a card | `claude-haiku-5-5` |
| Check a practice sentence | on submit | `claude-sonnet-5-5` |
| Script level (CEFR) | after import | `claude-haiku-5-5` |
| Explain a sentence | on Explain sentence, then cached | `claude-haiku-5-5` |
| Family, synonyms, collocations | together with the word explanation (one call) | `claude-haiku-5-5` |
| Chapter quick check | when the check opens, then cached | `claude-haiku-5-5` |

- **Hard-word finding** returns JSON such as `[{surface, lemma, start}]`. The prompt asks for
  words at B2 level and above (CEFR), plus idioms, and skips names and technical terms already
  explained in the text.
- **Word explanation** returns JSON
  `{pos, ipa, meaning, example}`. The meaning has to fit the given sentence and use simple
  English.
- **Script writing** uses a prompt modelled on Mnemo's `ai_history_prompt.md`: a title, a
  style, chapters with `CHAPTER n: NAME` lines and a conclusion, with true facts only.
  Generation is streamed into the editor.
- All calls go through one `AiClient` with retry, timeout, and clear error messages.

## Splitting into chapters

The splitter looks for these markers, in this order:
1. `CHAPTER n: …` lines, or `CONCLUSION`
2. Markdown `#` and `##` headings
3. `----` or `====` separator lines

If it finds none of them, it makes one chapter per about 1,500 words. It also removes
bracketed cues like `[NARRATOR]` and the header block. Unit tests run it on the AI history
script.

## Link with Mnemo ("same database")

Mnemo stores its data in its own private SQLite database, inside the Android app `app.mnemo`.
Android doesn't let one app open another app's private database file directly, so "same
database" needs one of these 2 options:

- **Option A (chosen on 30 Nov 2026): a Mnemo inbox.** Mnemo adds a small `ContentProvider`
  (`content://app.mnemo.inbox/words`), protected by a **signature permission**. Only apps
  signed with your keystore (the same `keystore.properties`) can write to it. Fasaha inserts
  each word into it, and Mnemo turns it into a card in its own database, so the card lands
  straight in Mnemo's database. This needs a small change in Mnemo.
  Built in phase 3 as `InboxProvider` in Mnemo, reached with `ContentResolver.call` on
  `content://<mnemo appId>.inbox` (methods `add`, `status`, `renameTopic`). The permission is
  `<mnemo appId>.permission.INBOX`, so the release and test builds of Mnemo can sit side by side.
- ~~**Option B: build Fasaha inside Mnemo**~~ (not chosen) as a new "Read" tab. Then it's truly one database,
  but it's no longer a separate app.

What a card holds (Mnemo already has the `vocab` note type):
- **Front:** the word
- **Back:** the meaning, the example, and the original sentence with the word in bold
- **Tags:** `from-reading`, `topic-<name>`
- **Deck:** see "Deck in Mnemo" below.

### Deck in Mnemo

Words go into one parent deck named after the app, with **one sub-deck per topic**, the same
topics as the library:

```
Fasaha
├── History of tech
├── Science
├── Psychology
└── …
```

This way your Mnemo decks match your reading library. You can study one topic's words, or the
whole `Fasaha` deck at once. Sub-decks are created the first time a word from that topic is
sent. If you rename a topic in the app, its sub-deck in Mnemo is renamed too. 

Each card also gets the tag `level-b2`, `level-c1` or `level-mine` (for words you marked
yourself), so you can filter them in Mnemo's Browse.

Duplicates are checked by lemma before inserting. `saved_word.mnemo_note_id` stores the id
that comes back from Mnemo.

## Notes on the new features
- **Seen it before:** after a chapter is imported, it's scanned for every saved lemma, and
  the matches are stored in `occurrence`. When a new word is saved, all chapters are
  scanned once. This is a simple text match on the word's forms, with no AI.
- **Known words:** filtered out of the AI's results before saving `hard_word`, and also sent
  to the AI as a short "skip these" list.
- **Listen (background playback):**
  - The speech runs in a `MediaSessionService` (Jetpack Media3), started as a **foreground
    service** of type `mediaPlayback`. That's what lets it keep playing with the screen off,
    after leaving the app, and even when the app is swiped away from recents.
  - Android `TextToSpeech` speaks one sentence at a time. `onRangeStart` and `onDone`
    drive the light-up in the reader and move on to the next sentence.
  - The `MediaSession` gives the notification and the lock-screen controls, headphone
    buttons, and Bluetooth and car controls, without extra code.
  - Audio focus: pause on a call or when another app takes the sound, and resume after a
    short interruption. `ACTION_AUDIO_BECOMING_NOISY` (headphones unplugged) pauses it.
  - Permissions: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, and
    `POST_NOTIFICATIONS` (asked the first time you press Listen, on Android 13+).
  - A partial wake lock is held only while speaking.
  - The position (chapter and sentence) is saved every sentence, so after a restart it
    resumes from the same sentence.
- **Reading level:** CEFR from the AI on import. "New words" = hard words minus known words
  minus words already sent to Mnemo, recomputed when those lists change.
- **Offline:** all reading data is local. AI requests made offline go into a small queue
  and are retried once the phone is online (WorkManager with a network constraint).
- **Learned count:** the Mnemo inbox gets a read-only `status` call that returns each sent
  note's state (new, learning or mature), using `mnemo_note_id`.

## In-app updates

The same method as Mnemo (`Ankii/composeApp/src/*/platform/Updater*.kt`), copied over:

- **Publishing:** `scripts/release.sh` builds the signed release APK, raises `versionCode`,
  and creates a GitHub Release tagged `v<versionCode>`, with the APK attached and the notes as
  the release text. Its own repository, for example `fasaha` next to `mnemo`.
- **Checking:** `Updater.check()` reads `https://api.github.com/repos/<owner>/fasaha/releases/latest`
  and compares the tag with the installed `versionCode`. It runs on app start (at most once
  every 24 hours) and from Settings.
- **Installing:** download the `.apk` (and check its size), then open the system installer
  through a `FileProvider`. Needs `REQUEST_INSTALL_PACKAGES`.
- **Why nothing is lost:** Android installs a new APK *over* the old one, keeping all app
  data, as long as the package name is the same (`app.fasaha`), it's **signed with the same
  key**, and `versionCode` is higher. So the keystore must never change or be lost. Keep a
  backup of it outside the computer.
- **Database changes** between versions use SQLDelight migrations (`<n>.sqm`), like Mnemo,
  so old data is upgraded on the first start. An automatic JSON backup is made before a
  migration runs.
- The debug build (`app.fasaha.debug`) never offers updates, like Mnemo's test build.
- **Signing key:** use the same keystore as Mnemo. It's also needed for the Mnemo inbox's
  signature permission.

## Widgets
- Built with **Jetpack Glance** (Compose-style widgets), with one `GlanceAppWidget` per
  widget and responsive sizes for 2×2 and 4×2.
- The widgets read from the same database. They're refreshed when reading progress, the
  streak or the library changes, and the listening widget is refreshed from the
  `MediaSession`.
- **Theme sync:** widgets read the same theme tokens as the app (one shared `FasahaTheme`
  object, never their own colours). Changing the theme calls `updateAll()` on every widget, so
  they redraw at once. After an app update, `ACTION_MY_PACKAGE_REPLACED` redraws them too.
- Buttons use Glance actions: open the reader at a script, or send play/pause/−10s to the
  media service.

## Backup
- A JSON export and import of everything (topics, scripts, highlights and words).
- Optional Firebase sync later, under `users/{uid}/…` with the same rules as Mnemo.

## Sync
Optional, Android only, release build only (the debug build never signs in). Google sign-in
through Credential Manager, then Firebase Auth. The whole backup JSON (see Backup) is gzipped and
stored in chunks at `users/{uid}/fasaha/{meta, chunk_i}` in Mnemo's Firebase project.
Each phone remembers the hashes from its last sync. If only one side changed, that side wins
whole (so deletions travel). If both changed, `SyncMerge` joins them by natural keys (a script by
title and text length, a chapter by script and number, a word by lemma) and the newest reading
place wins. Sync runs on start, when the app goes to the background, and from Settings.
Needs `composeApp/google-services.json`; without it the Sync item says it isn't set up.

## Tests
- Unit tests: the splitter, cue removal, highlight offset re-matching, and duplicate checks.
- A fake `AiClient` for tests, so they never call the real API.
- An end-to-end test: paste the AI history script, tap a word, and check that the Mnemo
  inbox received the word.
