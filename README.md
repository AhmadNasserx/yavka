<p align="center">
  <a href="docs/media/yavka-film.mp4"><img src="docs/media/yavka.gif" width="800" alt="Clips from the Yavka film: Voron the raven, the cover identities, the course as a metro line, and a birthday greeting"></a>
</p>

<h1 align="center">Yavka</h1>

<p align="center">
  You have a new name to learn. And a language.<br>
  <a href="docs/media/yavka-film.mp4"><b>Watch the film</b></a> (74 seconds, with sound)
</p>

Yavka (Явка, a secret meeting place) is an Android app that teaches Russian as spy training. You get a cover identity, a raven named Voron as your handler, and a course that runs from your first letter to C1.

An iPhone version is in progress, and so far it has only the cover screen.

It works offline, with no account, no network access and no analytics.

## Inside the app

<table>
  <tr>
    <td width="25%" valign="top" align="center"><b>Setup</b><br><img src="docs/media/setup.png" width="100%" alt="Setup asks for a name and birthday, both optional"><br>Voron learns your name and birthday, and remembers both.</td>
    <td width="25%" valign="top" align="center"><b>Cipher</b><br><img src="docs/media/cipher.png" width="100%" alt="The cipher room with the alphabet split into groups"><br>33 letters in six groups, cracked one group at a time.</td>
    <td width="25%" valign="top" align="center"><b>Route</b><br><img src="docs/media/route.png" width="100%" alt="The route, with a unit and its six steps"><br>48 units on one line, six steps in each.</td>
    <td width="25%" valign="top" align="center"><b>Briefing</b><br><img src="docs/media/briefing.png" width="100%" alt="A grammar briefing with a table, examples and a field tip"><br>The grammar on one page, before you need it.</td>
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

That is 1,152 words in all. Each Russian word also gets its sound in English letters underneath (спаси́бо, spa-SEE-ba), which can be switched off in Settings. Each unit has three lessons, a timed drill, a radio intercept to listen to, and an operation. Words come back for review just before you would forget them, scheduled with FSRS.

Beside the main line there are:

- **Legend:** 14 short talks about yourself, learned by heart so you always have something to say.
- **Numbers station:** Russian numbers read through radio static.
- **Shadowing:** speaking along with the voice at the speed you choose.
- **Four home screen widgets:** Match, Pocket card, Orders and Next stop.

The exercises borrow from how diplomats and military linguists are trained. The app lists its sources on the methods screen, and [docs/research.md](docs/research.md) has the notes.

## Voron

Voron reacts when you press him. Tap his head and he leans in, tap a wing and he waves, tap his body and he hops. Four quick taps ruffle his feathers. On your birthday he greets you in Russian.

## Build it

You need JDK 17 or newer, the Android SDK with platform 37, and a phone or emulator on Android 8.0 or later.

```sh
git clone https://github.com/AhmadNasserx/yavka.git
cd yavka
./gradlew :app:installDebug
```

Spoken Russian comes from the phone's own text-to-speech. If the Russian voice is missing, the app offers to install it.

Run the tests and check the course files:

```sh
./gradlew testDebugUnitTest :core:engine:jvmTest :core:design:testAndroidHostTest :feature:home:testAndroidHostTest
python tools/validate_content.py
python tools/validate_extras.py
```

## Downloads

The builds on GitHub are started by hand from the **Actions** tab, never by a push. Each run keeps its files as artifacts: `Yavka-android` (APK), `Yavka-iphone-unsigned` (IPA) and `Yavka-iphone-simulator` (ZIP). They are in the run's **Artifacts** list.

An APK from GitHub is signed with a different key than one you build on your own computer, so Android will not install one over the other. Uninstall the copy you have first; that deletes your progress.

## Install on an iPhone

The iPhone version is in progress and has only the cover screen so far. [Install with SideStore](docs/install-iphone.md) explains how to put the IPA on your phone for free.

## How the code is laid out

Kotlin and Jetpack Compose, with Glance for the widgets, Room and DataStore for storage.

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
