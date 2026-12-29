<p align="center">
  <a href="docs/media/yavka-film.mp4"><img src="docs/media/yavka.gif" width="800" alt="Clips from the Yavka film: Voron the raven, the cover identities, the course as a metro line, and a birthday greeting"></a>
</p>

<h1 align="center">Yavka</h1>

<p align="center">
  You have a new name to learn. And a language.<br>
  <a href="docs/media/yavka-film.mp4"><b>Watch the film</b></a> (74 seconds, with sound)
</p>

Yavka (Явка, a secret meeting place) is a free Russian course for Android, dressed as spy training. You get a cover identity, a raven named Voron as your handler, and 48 units that run from your first letter to C1 grammar.

- **Offline.** The whole course is in the app.
- **Private.** No account, no ads, no analytics. The app does not ask for internet permission.
- **Readable from day one.** Every new word shows its sound in English letters: спаси́бо, spa-SEE-ba.

## Get it

- **Android** (8.0 or later): download the APK from [Releases](https://github.com/AhmadNasserx/yavka/releases/latest), open it on your phone and allow the install.
- **iPhone** (in progress): only the cover identity screen so far. To try it, follow [Install on an iPhone](docs/install-iphone.md).

Spoken Russian comes from your phone's own text-to-speech. If the Russian voice is missing, the app offers to install it.

## Inside the app

<table>
  <tr>
    <td width="25%" valign="top" align="center"><b>Cipher</b><br><img src="docs/media/cipher.png" width="100%" alt="The cipher room with the alphabet split into groups"><br>33 letters in six groups, cracked one group at a time.</td>
    <td width="25%" valign="top" align="center"><b>Route</b><br><img src="docs/media/route.png" width="100%" alt="The route, with a unit and its six steps"><br>48 units on one line, six steps in each.</td>
    <td width="25%" valign="top" align="center"><b>Briefing</b><br><img src="docs/media/briefing.png" width="100%" alt="A grammar briefing with a table, examples and a field tip"><br>The grammar on one page, before you need it.</td>
    <td width="25%" valign="top" align="center"><b>Lesson</b><br><img src="docs/media/lesson.png" width="100%" alt="A new word in print, in handwriting and in English letters, with an example sentence"><br>Each word in print, in handwriting and by sound.</td>
  </tr>
  <tr>
    <td width="25%" valign="top" align="center"><b>Operation</b><br><img src="docs/media/operation.png" width="100%" alt="An operation: a waiter asks a question and three replies are offered"><br>Talk your way through a scene. Bad replies wear your cover thin.</td>
    <td width="25%" valign="top" align="center"><b>Practice</b><br><img src="docs/media/practice.png" width="100%" alt="The practice hub with drills and games"><br>Drills, numbers through static, shadowing and more.</td>
    <td width="25%" valign="top" align="center"><b>Kim's tray</b><br><img src="docs/media/kims-tray.png" width="100%" alt="Kim's tray, with five items to memorise"><br>Memorise the items, then spot the one that is gone.</td>
    <td width="25%" valign="top" align="center"><b>Album</b><br><img src="docs/media/album.png" width="100%" alt="The album of matchbox labels"><br>Every finished unit earns its own matchbox label.</td>
  </tr>
</table>

## The course

| Stage | Level | Units |
|---|---|---:|
| Arrival, Прибытие | A1 | 10 |
| Cover, Легенда | A2 | 10 |
| Contact, Контакт | B1 | 10 |
| Network, Сеть | B2 | 10 |
| Native ground, Своя земля | C1 | 8 |

That is 1,152 words in all. Each unit has three lessons, a timed drill, a radio intercept to listen to, and an operation. Words come back for review just before you would forget them, scheduled with FSRS.

No app makes anyone fluent on its own. Yavka covers grammar to C1, but real C1 takes years of reading and talking with people.

Beside the main line there are:

- **Legend:** 14 short talks about yourself, learned by heart so you always have something to say.
- **Numbers station:** Russian numbers read through radio static.
- **Shadowing:** speaking along with the voice at the speed you choose.
- **Four home screen widgets:** Match, Pocket card, Orders and Next stop.

The exercises borrow from published accounts of how diplomats and military linguists are trained. The app lists its sources, and [docs/research.md](docs/research.md) says how strong the evidence is for each method.

## Voron

Voron reacts when you press him. Tap his head and he leans in, tap a wing and he waves, tap his body and he hops. Four quick taps ruffle his feathers. On your birthday he greets you in Russian.

## Privacy

Your progress, name and birthday stay on your phone. Name and birthday are optional. Speaking exercises use your phone's speech recognition and ask it to work offline. On some phones that service may still send audio to its maker, so you can turn speaking off in Settings.

## Build it

You need JDK 17 or newer, the Android SDK with platform 37, and a phone or emulator on Android 8.0 or later.

```sh
git clone https://github.com/AhmadNasserx/yavka.git
cd yavka
./gradlew :app:installDebug
```

Run the tests and check the course files:

```sh
./gradlew testDebugUnitTest :core:engine:jvmTest :core:design:testAndroidHostTest :feature:home:testAndroidHostTest
python tools/validate_content.py
python tools/validate_extras.py
```

The iPhone app needs a Mac with Xcode. See [iosApp/README.md](iosApp/README.md).

## How the code is laid out

Kotlin and Compose, with Glance for the widgets, and Room and DataStore for storage. The iPhone app shares the engine, the design and its screens through Compose Multiplatform.

| Path | What it holds |
|---|---|
| `app` | Activity, navigation, icon |
| `core/engine` | Course models, scheduling, sessions and answer checking, in plain Kotlin |
| `core/data` | Course loading, database and settings |
| `core/audio` | Speech, recognition, sound effects and haptics |
| `core/design` | Theme, components, poster art and Voron |
| `feature/*` | Home, lessons, games and field work |
| `widget` | Home screen widgets and reminders |
| `shared` | The iPhone entry point, a Kotlin framework that draws the shared Compose screens |
| `iosApp` | The SwiftUI shell and UI tests for iPhone |
| `content` | The whole course as JSON |

The app was first called Legenda, so the code packages are still named `app.legenda`.

More detail: [architecture](docs/architecture.md), [design](docs/ui.md), [writing course content](docs/content-spec.md).

## Contributing

Corrections to the Russian are the most useful help. If a translation, stress mark or pronunciation looks wrong, [open an issue](https://github.com/AhmadNasserx/yavka/issues) with the word and the unit. To change the course itself, read [writing course content](docs/content-spec.md) and run the two checks above.

## Credits

- Fonts: [Rubik](https://github.com/googlefonts/rubik), [Oswald](https://github.com/googlefonts/OswaldFont) and Marck Script, under the SIL Open Font License. The license texts are in [licenses](licenses).
- Review schedule: the [FSRS](https://github.com/open-spaced-repetition) memory model.

## License

- **Code:** [GNU General Public License v3.0](LICENSE).
- **Course, Voron and artwork:** [Creative Commons Attribution-ShareAlike 4.0](licenses/CC-BY-SA-4.0.txt). This covers `content`, `art`, `docs/media`, the app icon and the drawings of Voron, wherever they appear in the project. Credit Ahmad Nasser and link to this repository.
- **Fonts:** SIL Open Font License 1.1, as listed above.

Yavka is an independent project. It is not connected to any intelligence agency, government or language school named in its sources.
