# Fasaha (فصاحة)

**Read stories you love, learn the words in them, and listen when your eyes are tired.**

Fasaha means fluency and eloquence. It's an Android app for reading long narrated stories in
English: keep them by topic, highlight the lines you love, tap a hard word for its meaning and
an example, and send it to [Mnemo](https://github.com/shnefix/mnemo) to learn.

<p align="center">
  <img src="docs/screenshots/home.png" width="200" alt="Home page with the Continue card and two shelves of stories">
  <img src="docs/screenshots/reader.png" width="200" alt="The reader with a chapter open">
  <img src="docs/screenshots/listening.png" width="200" alt="Listening, with the sentence being read lit up">
  <img src="docs/screenshots/words.png" width="200" alt="Saved words, ready to send to Mnemo">
</p>

## Download

Get the latest APK from **[Releases](https://github.com/shnefix/fasaha/releases/latest)** and
open it on your phone (Android 8.0 or newer). You may need to allow your browser to install
apps. After that, Fasaha tells you when a new version is ready and updates itself in one tap.

## What it does

- **A library of stories:** 47 stories to download from **Get stories**, in 11 topics:
  History, Science, Psychology, Nature, Ideas, History of tech, Language, Explorers,
  Everyday inventions, Ancient mysteries and True crime. Each one is told in six chapters
  and a conclusion. When a story gets a new version, Fasaha offers it, and your highlights,
  bookmarks and shelf stay where they were. Add your own by pasting text, or write one with AI.
- **A calm reader:** chapters, adjustable fonts, focus mode, bookmarks, and your place saved
  where you stopped.
- **Hard words, explained:** words at B2 level and above are underlined. Tap one for a simple
  meaning, an example, the word family, synonyms and common word pairs.
- **Highlights:** keep the sentences you love, and ask for any sentence to be explained.
- **Listen:** Fasaha reads aloud sentence by sentence, lighting up each one. It keeps playing
  with the screen off, and you can control it from the notification and the lock screen, with
  −10s, previous, next and a sleep timer.

  <img src="docs/screenshots/notification.png" width="360" alt="The listening notification">
- **Learn with Mnemo:** send saved words to Mnemo as flashcards with one tap.
- **Your progress:** a reading streak, weekly stats, and a quick check after each chapter.
- **Sync (optional):** sign in with Google to keep your library the same on every phone.
- **Home-screen widgets:** Continue reading, the listening player, your streak and your shelf.

## Five themes

Tidepool, OLED Tidepool, Nocturne, Grove and Marquee. Each has its own illustration, colours
and fonts.

<img src="docs/screenshots/themes.png" alt="The home page in each of the five themes">

## Build it yourself

You need JDK 17 or newer and the Android SDK.

```bash
./gradlew :composeApp:assembleRelease   # the Android APK
make catalog                            # rebuild catalog/ from stories/*.txt
make catalog-scan                       # pre-mark hard words and summaries (uses your API key)
make dev                                # the desktop version, for quick testing
make test                               # tests
```

The AI features (word explanations, summaries, Write with AI) use your own Anthropic API key,
which you add in Settings. It is stored encrypted on the phone. Sync needs a Firebase project
(`composeApp/google-services.json`), and the app works fully without it.

Releases go out with `scripts/release.sh "change in plain words" …`. It refuses to publish if
the tests fail, if the version isn't above the last release, or if `~/.android/debug.keystore`
isn't the key in `scripts/signing-sha256.txt`. A different key couldn't update the phones.

## More

The plan, design and technical notes are in [docs/](docs/README.md), and the design mock-ups are
in `design ideas/`.
