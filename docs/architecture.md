# Yavka: architecture and contracts

Native Android, Kotlin, Jetpack Compose, Glance widgets; an iPhone version is in progress, shared through Kotlin Multiplatform (see [iPhone](#iphone)). Offline: no account, no network, no analytics.
applicationId `app.yavka` (code packages stay under `app.legenda`), display name "Yavka", minSdk 26, compileSdk 37, targetSdk 36, Java 17 bytecode, version 1.0.0.

## Toolchain (pin exactly, version catalog `gradle/libs.versions.toml`)
Gradle 9.9.4 wrapper, AGP 9.5.3 (built-in Kotlin: do NOT apply org.jetbrains.kotlin.android), Kotlin 2.5.0, KSP 2.3.16, Compose BOM 2026.09.00 (material3), activity-compose 1.13.1, navigation-compose 2.10.2 (type-safe routes), lifecycle 2.11.1, Room 2.8.5, DataStore preferences 1.3.0, WorkManager 2.12.0, Glance 1.2.0 (glance-appwidget, glance-material3), core-ktx 1.20.0, core-splashscreen 1.2.0, kotlinx-serialization-json 1.13.0, coroutines 1.11.0, JUnit 4.13.2, kotlinx-coroutines-test. No other libraries.

## Modules
| Module | Kind | Package | Contains |
|---|---|---|---|
| :core:engine | Kotlin Multiplatform (JVM, iOS) | app.legenda.core.engine | models, FSRS, session builder, answer checking, progress rules, routes. Pure, unit tested, in `commonMain` |
| :core:data | Android lib | app.legenda.core.data | content loading, Room, DataStore, repositories, `AppGraph` |
| :core:audio | Android lib | app.legenda.core.audio | text to speech, radio static, speech recognition, recorder, sound effects, haptics |
| :core:design | KMP library + Compose (Android, iOS) | app.legenda.core.design | theme, components, art, Cyrillic keyboard in `commonMain`; fonts, reduce motion and day names as `expect`/`actual` |
| :feature:home | KMP library + Compose (Android, iOS) | app.legenda.feature.home | onboarding, route map, practice hub, archive, file (profile), settings, methods, matchbox album; screens move to `commonMain` one by one |
| :feature:session | Android lib + Compose | app.legenda.feature.session | exercise player, briefing, debrief |
| :feature:games | Android lib + Compose | app.legenda.feature.games | cipher (alphabet), numbers station, Kim's tray |
| :feature:field | Android lib + Compose | app.legenda.feature.field | operation, intercept, shadowing, legend builder and islands |
| :widget | Android lib | app.legenda.widget | Glance widgets, reminders, workers |
| :shared | KMP framework, iOS only (static `YavkaShared`) + Compose | app.legenda.shared | the iPhone entry point: `MainViewController`, loading `legend.json`, the cover step |
| :app | Android app | app.legenda | MainActivity, NavHost, icon, manifest |

Dependencies: engine <- data, audio, design <- feature:*, widget <- app. Features never depend on each other. Features depend on engine, data, audio, design. `:shared` depends on engine, design and feature:home only, and has no Android target. Course files live in `content/` at the repo root and are added as an assets source directory of :core:data (`units/…`, `extras/…`, `index.json`).

Build only through `bash tools/gw.sh <tasks>` (serialises concurrent builds). Build your own module, never the whole project, unless you are the integrator.

## iPhone
The iPhone version is in progress. It shares code with the Android app through Kotlin Multiplatform and draws the shared screens with Compose Multiplatform. Only the cover step exists on iPhone so far: the app opens on that screen, and the intro, personal details and decode quiz are not built for iOS yet.

- **Shared:** the `commonMain` code of `:core:engine` (models, scheduling, sessions, answer checking, progress rules, routes), the `commonMain` code of `:core:design` (theme, components, art) and the iOS-capable parts of `:feature:home`.
- **Still Android only:** speech, speech recognition, storage (Room and DataStore), reminders, widgets, sound effects and haptics, and every screen that has not moved to `commonMain` yet (session, games, field, most of home).
- **expect/actual in :core:design:** fonts, reduce motion and day names. The Android actuals stay in `androidMain`; the iOS actuals are in `iosMain`.
- **Fonts and legend:** the iPhone app reads `rubik.ttf`, `oswald.ttf` and `marck_script.ttf` from the app bundle, from the same files as Android (`core/design/src/androidMain/res/font`). `legend.json` (from `content/extras/legend.json`) is copied to the root of the app bundle and read once by `:shared` as UTF-8, decoded with the same `Json { ignoreUnknownKeys = true }` as `:core:data`. A missing or damaged file shows a message on screen.
- **Moving a screen:** a new screen moves from `androidMain` to `commonMain` in `:feature:home` or `:core:design`, then gets an entry in `:shared`. Nothing else changes on the Android side.
- **Building:** on a Mac with Xcode, open `iosApp/iosApp.xcodeproj` and press Run. The Run Script phase builds the framework with `./gradlew :shared:embedAndSignAppleFrameworkForXcode`. Without a Mac, the GitHub workflow `.github/workflows/ios.yml` builds the simulator and device apps and uploads them as artifacts. The Kotlin/Native iOS toolchain is large, so compiling `:shared` for the iOS targets is done on a Mac or by the workflow, not on a Windows machine.
- **Details:** [`iosApp/README.md`](../iosApp/README.md) covers the Xcode project, the UI tests and the artifacts.

## Contracts: :core:engine (create exactly; bodies implemented by the module owner)
```kotlin
package app.legenda.core.engine.model
@Serializable data class CourseUnit(val id: String, val stage: Int, val order: Int, val title: String, val titleRu: String, val goal: String, val briefing: Briefing, val words: List<Word>, val sentences: List<Sentence>, val drills: List<Drill>, val intercept: Intercept, val operation: Operation)
@Serializable data class Briefing(val title: String, val blocks: List<Block>)
@Serializable data class Block(val kind: String, val text: String? = null, val ru: String? = null, val en: String? = null, val rows: List<List<String>>? = null)
@Serializable data class Word(val id: String, val ru: String, val en: String, val pos: String, val hint: String? = null, val gender: String? = null, val pair: String? = null) // id "s1u01w01"; unitId = id.take(5)
@Serializable data class Sentence(val id: String, val ru: String, val en: String, val focus: String, val distractors: List<String>)
@Serializable data class Drill(val id: String, val kind: String, val instruction: String, val model: DrillModel, val items: List<DrillItem>)
@Serializable data class DrillModel(val cue: String, val answer: String)
@Serializable data class DrillItem(val cue: String, val answer: String, val distractors: List<String>)
@Serializable data class Intercept(val id: String, val title: String, val setting: String, val lines: List<Line>, val questions: List<Question>)
@Serializable data class Line(val speaker: String, val ru: String, val en: String)
@Serializable data class Question(val q: String, val choices: List<String>, val answer: Int)
@Serializable data class Operation(val id: String, val title: String, val setting: String, val brief: String, val npc: Npc, val start: String, val nodes: List<Node>)
@Serializable data class Npc(val name: String, val role: String)
@Serializable data class Node(val id: String, val ru: String, val en: String, val replies: List<Reply>)
@Serializable data class Reply(val ru: String, val en: String, val quality: String, val feedback: String, val next: String)
// index.json, generated by tools/build_index.py
@Serializable data class CourseIndex(val stages: List<Stage>, val words: List<Word>)
@Serializable data class Stage(val number: Int, val title: String, val titleRu: String, val cefr: String, val ilr: String, val units: List<UnitSummary>)
@Serializable data class UnitSummary(val id: String, val stage: Int, val order: Int, val title: String, val titleRu: String, val goal: String)
// extras: exact shapes in docs/extras-spec.md -> Alphabet(groups: List<LetterGroup>), LetterGroup(id,title,strategy,letters,decode), Letter(id,upper,lower,translit,sound,hint,words: List<Pair2>,confusable), Pair2(ru,en),
// LegendPack(names: List<LegendName>, towns: List<Town>, jobs: List<Job>, islands: List<Island>), LegendName(gender,first,patronymic,surname), Town(ru,prep,gen,en), Job(ru,en,instr), Island(id,cefr,title,titleRu,when,lines: List<Pair2>,slots: List<Slot>), Slot(key,label,options: List<Pair2>),
// TrayPack(sets: List<TraySet>), TraySet(id,title,cefr,items: List<TrayItem>), TrayItem(ru,en,emoji), SurvivalPack(phrases: List<Survival>), Survival(ru,en,when). Use @SerialName("when") val whenToUse.
@Serializable data class MethodCard(val id: String, val title: String, val claim: String, val inApp: String, val source: String, val url: String) // extras/methods.json: {"cards":[...]} -> MethodPack

enum class UnitStep { LESSON_1, LESSON_2, LESSON_3, DRILL, INTERCEPT, OPERATION }   // done in this order; briefing opens before LESSON_1 and stays readable
```
```kotlin
package app.legenda.core.engine.text
object Pronunciation { fun of(ru: String): String /* how a Russian text is said in English letters, stress capitalised, e.g. спаси́бо -> spa-SEE-ba; pure, no android.* */ }
object Ru { fun strip(s: String): String  /* remove U+0301 */; fun normalize(s: String): String /* strip, lowercase, ё->е, drop punctuation, collapse spaces */; fun tokens(s: String): List<String> /* words for tile building, punctuation removed, stress kept */ }
enum class Verdict { EXACT, TYPO, WRONG }  // TYPO: one edit in words of 5+ letters, never when the typo turns it into another inflected ending of <=2 final letters
object AnswerChecker { fun check(given: String, expected: String): Verdict }
data class WordHit(val word: String, val hit: Boolean)
data class SpeechScore(val percent: Int, val words: List<WordHit>)
object SpeechScorer { fun score(heard: String, expected: String): SpeechScore } // LCS alignment over normalized words, near matches (edit distance <= 1 for 4+ letters) count
object RuNumbers { fun words(n: Int): String /* 0..9999, stressed nominative cardinal */ }
```
```kotlin
package app.legenda.core.engine.srs
enum class Grade { AGAIN, HARD, GOOD, EASY }
data class MemoryState(val stability: Double, val difficulty: Double, val reps: Int, val lapses: Int, val lastReview: Long, val due: Long)
object Fsrs { const val TARGET_RETENTION = 0.9; fun next(state: MemoryState?, grade: Grade, now: Long): MemoryState; fun retrievability(state: MemoryState, now: Long): Double
  fun grade(correct: Boolean, latencyMs: Long, expectedMs: Long, hinted: Boolean): Grade } // wrong=AGAIN; hinted or > 2x expected=HARD; < 0.6x expected=EASY; else GOOD
```
```kotlin
package app.legenda.core.engine.session
enum class SessionKind { LESSON, REVIEW, QUICK, DRILL, LISTENING, EXAM }
sealed interface Exercise { val id: String; val wordId: String?; val expectedMs: Long
  data class Teach(..., val word: Word, val example: Sentence?) : Exercise
  data class PickMeaning(..., val word: Word, val choices: List<String>, val answer: Int) : Exercise        // ru shown and spoken -> en
  data class PickRussian(..., val word: Word, val choices: List<String>, val answer: Int) : Exercise        // en -> ru
  data class ListenPick(..., val word: Word, val choices: List<String>, val answer: Int) : Exercise         // audio only -> ru
  data class TypeWord(..., val word: Word) : Exercise                                                        // en -> typed ru on the in-app keyboard
  data class Match(..., val pairs: List<Word>) : Exercise                                                    // five pairs
  data class Build(..., val sentence: Sentence, val tiles: List<String>, val answer: List<String>, val audioOnly: Boolean) : Exercise // audioOnly = dictation
  data class Cloze(..., val sentence: Sentence, val before: String, val after: String, val choices: List<String>, val answer: Int) : Exercise
  data class Speak(..., val sentence: Sentence) : Exercise
  data class DrillCard(..., val instruction: String, val model: DrillModel, val cue: String, val choices: List<String>, val answer: Int, val limitMs: Long) : Exercise }
class SessionBuilder(private val random: kotlin.random.Random = kotlin.random.Random.Default) {
  fun lesson(unit: CourseUnit, part: Int /*0..2*/, speaking: Boolean): List<Exercise>   // 8 new words, 4 sentences; 18 to 22 items; teach in pairs, then recognition -> recall -> production, spaced inside the lesson
  fun review(words: List<Word>, sentences: List<Sentence>, pool: List<Word>, stateOf: (String) -> MemoryState?, speaking: Boolean, limit: Int): List<Exercise>  // harder formats as stability grows; interleaves units
  fun drill(unit: CourseUnit): List<Exercise>           // both drills interleaved, limitMs shrinks 9000 -> 5000
  fun listening(words: List<Word>, sentences: List<Sentence>, pool: List<Word>, limit: Int): List<Exercise>
  fun exam(units: List<CourseUnit>): List<Exercise> }   // 24 items across the units, no teaching
```
```kotlin
package app.legenda.core.engine.progress
data class Rank(val index: Int, val title: String, val titleRu: String, val minXp: Int)
object Ranks { val all: List<Rank>; fun of(xp: Int): Rank; fun next(xp: Int): Rank? }  // Recruit Новобра́нец 0, Courier Курье́р 150, Observer Наблюда́тель 500, Listener Слуха́ч 1200, Go-between Связно́й 2500, Interpreter Перево́дчик 5000, Insider Свой челове́к 9000, Resident Резиде́нт 15000, Ghost Неви́димка 24000, Legend Леге́нда 40000
enum class OrderType { EARN_XP, REVIEW_WORDS, PERFECT_SESSION, LISTEN, SPEAK, FAST_ANSWERS, FINISH_STEP, STATION_ROUND }
data class DailyOrder(val type: OrderType, val title: String, val target: Int, val progress: Int, val reward: Int) { val done get() = progress >= target }
object DailyOrders { fun forDay(epochDay: Long, hasReviews: Boolean, speaking: Boolean): List<DailyOrder> } // 3, deterministic per day, varied, achievable in about 10 minutes together
data class StreakState(val count: Int, val best: Int, val lastDay: Long?, val safeHouses: Int /*0..2 streak freezes*/, val coveredDays: Set<Long>)
object Streaks { fun onActivity(s: StreakState, today: Long): StreakState; fun current(s: StreakState, today: Long): StreakState } // missed days consume safe houses automatically; one earned every 7 day milestone
data class SessionResult(val kind: SessionKind?, val source: String, val unitId: String?, val step: UnitStep?, val correct: Int, val total: Int, val fastAnswers: Int, val bestCombo: Int, val spoken: Int, val listened: Int, val durationMs: Long)
object XpRules { fun xp(r: SessionResult): Int }  // correct + combo bonus + perfect bonus + first-completion bonus, about 15 to 40 per session
data class SessionReward(val xp: Int, val rankUp: Rank?, val streak: StreakState, val streakExtended: Boolean, val ordersCompleted: List<DailyOrder>, val labelUnlocked: String? /* unitId */, val goalReached: Boolean)
```
```kotlin
package app.legenda.core.engine.nav
@Serializable sealed interface Route { Onboarding; Main(tab: Int = 0); Briefing(unitId); Session(kind: SessionKind, unitId: String? = null, step: UnitStep? = null, stage: Int? = null); Intercept(unitId); Operation(unitId); Shadow(unitId: String? = null); CipherHub; Cipher(groupId); Station; Tray; Legend; Island(islandId); Methods; Album; Settings } // each nested, @Serializable data object / data class
typealias Navigate = (Route) -> Unit
```

## Contracts: :core:data
```kotlin
class AppGraph(context) { val course: CourseRepository; val progress: ProgressRepository; val settings: SettingsRepository; val speaker... no: audio is separate
  companion object { fun get(context: Context): AppGraph } }  // process singleton
interface CourseRepository { suspend fun index(): CourseIndex; suspend fun unit(id: String): CourseUnit; suspend fun alphabet(): Alphabet; suspend fun legend(): LegendPack; suspend fun trays(): TrayPack; suspend fun survival(): SurvivalPack; suspend fun methods(): MethodPack }
data class CardInfo(val word: Word, val state: MemoryState)
data class ProgressState(val xp: Int, val todayXp: Int, val rank: Rank, val nextRank: Rank?, val streak: StreakState, val activeToday: Boolean, val orders: List<DailyOrder>, val dueCount: Int, val learnedCount: Int, val matureCount: Int /*stability > 21 days*/, val stepsDone: Map<String, Set<UnitStep>>, val unlockedStage: Int, val currentUnitId: String, val nextStep: UnitStep, val cipherDone: Set<String>, val week: List<Int> /*XP for the last 7 days, oldest first*/, val stationBest: Int, val trayBest: Int, val minutesTotal: Int, val hardest: List<CardInfo> /*top 5 lapses*/)
interface ProgressRepository {
  val state: Flow<ProgressState>
  suspend fun recordAnswer(wordId: String, grade: Grade)            // creates or updates the FSRS card
  suspend fun memory(wordId: String): MemoryState?
  suspend fun due(limit: Int): List<CardInfo>; suspend fun learned(): List<CardInfo>; suspend fun weakest(limit: Int): List<CardInfo>
  suspend fun finish(result: SessionResult): SessionReward           // the only place that awards XP, streak, orders, steps
  suspend fun finishCipher(groupId: String); suspend fun setStageUnlocked(stage: Int); suspend fun submitScore(game: String /*station|tray*/, score: Int): Boolean /* new best */
  suspend fun reset() }
data class LegendProfile(val first: String, val patronymic: String, val surname: String, val gender: String, val townRu: String, val jobRu: String, val slots: Map<String, String> /* "islandId.key" -> option ru */)
data class AppSettings(val onboarded: Boolean, val dailyGoalXp: Int /*20,40,70,110*/, val reminderHour: Int, val remindersOn: Boolean, val speaking: Boolean, val sounds: Boolean, val haptics: Boolean, val stressMarks: Boolean, val pronunciation: Boolean /* English-letter sound line under Russian, default true; DataStore key pronunciation */, val immersion: Boolean /* Russian labels in the UI */, val speechRate: Float, val theme: String /*system|light|dark*/, val legend: LegendProfile?, val realName: String /* "" when not given; DataStore key real_name */, val birthday: LocalDate? /* ISO text under key birthday; invalid text reads as null */)
interface SettingsRepository { val settings: Flow<AppSettings>; suspend fun update(transform: (AppSettings) -> AppSettings) }
object Birthday { isToday(birthday: LocalDate?, today: LocalDate): Boolean /* 29 Feb celebrated 28 Feb in other years */; age(birthday, today): Int; check(day, month, year: String, today): BirthdayCheck /* Empty, Partial, Impossible, Future, Valid(date) */; parse(day, month, year, today): LocalDate?; cleanName(raw: String): String /* max 24 code points */ } and `AppDays.localDate()`; pure, in :core:data, unit tested. The name and birthday never leave the phone: AndroidManifest sets allowBackup="false" and has no data extraction rules.
```
A unit is unlocked when its stage <= unlockedStage and every earlier unit in that stage is complete, or the unit is the first of its stage. Finishing all units of a stage, or passing its EXAM at 80 percent, unlocks the next. After any progress change the repository calls `AppGraph.onProgressChanged` (a nullable `suspend (Context) -> Unit` hook that :widget sets to refresh widgets).

## Contracts: :core:audio
```kotlin
class Audio private constructor(context) { companion object { fun get(context: Context): Audio }
  val ttsStatus: StateFlow<TtsStatus>            // CHECKING, READY, MISSING_VOICE, UNAVAILABLE
  suspend fun speak(text: String, rate: Float = 1f, voice: Int = 0 /* index into the available Russian voices, wraps */, static: Float = 0f /*0..1 radio noise under the voice*/)  // strips stress marks, suspends until finished, cancels the previous utterance
  val voiceCount: Int; fun stop(); fun installVoiceIntent(): Intent
  fun effect(e: Effect); fun haptic(h: Haptic)   // respect flags soundsOn / hapticsOn (public vars)
  val canRecognize: Boolean; suspend fun listen(maxMs: Long = 8000, onLevel: (Float) -> Unit = {}): ListenResult // ru-RU SpeechRecognizer, prefers offline; ListenResult.Heard(text) | NoSpeech | Unavailable(reason)
}
enum class Effect { TAP, CORRECT, WRONG, COMBO, STAMP, FINISH, STATIC_BURST, TICK }  // synthesised PCM, no audio files
enum class Haptic { LIGHT, SUCCESS, ERROR, HEAVY }
```

## Contracts: :core:design (names and signatures the features use)
See docs/ui.md for look and behaviour.
```kotlin
@Composable fun LegendaTheme(dark: Boolean, content: @Composable () -> Unit)
object Lg { val colors: LgColors @Composable get; val type: LgType @Composable get; val space: LgSpace; val shape: LgShape }
data class LgColors(val wall, surface, raised, ink, inkMuted, line, primary, primaryEdge, onPrimary, primarySoft, good, goodEdge, goodSoft, red, redEdge, onRed, redSoft, mustard, mustardEdge, onMustard, mustardSoft: Color, val isDark: Boolean)
fun stageColor(stage: Int, dark: Boolean): Color
data class LgType(val poster, title, heading, body, bodyStrong, label, small, russianHero, russian, cursive: TextStyle)
@Composable fun Screen(title: String?, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, bottomBar: @Composable () -> Unit = {}, content: @Composable (PaddingValues) -> Unit)
@Composable fun PressButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, tone: Tone = Tone.PRIMARY, enabled: Boolean = true, icon: LgIcon? = null)   // Tone: PRIMARY, RED, MUSTARD, PLAIN
@Composable fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: LgIcon? = null)
@Composable fun ChoiceCard(text: String, state: ChoiceState, onClick: () -> Unit, modifier: Modifier = Modifier, supporting: String? = null, russian: Boolean = false)  // ChoiceState: IDLE, SELECTED, CORRECT, WRONG, DIMMED
@Composable fun Tile(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, state: ChoiceState = ChoiceState.IDLE)
@Composable fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: PaddingValues = PaddingValues(16.dp), content: @Composable ColumnScope.() -> Unit)
@Composable fun ProgressStrip(progress: Float, modifier: Modifier = Modifier, color: Color = Lg.colors.primary)
@Composable fun StatRow / LabelValue(label: String, value: String, modifier: Modifier = Modifier)
@Composable fun RussianText(text: String, modifier: Modifier = Modifier, style: TextStyle = Lg.type.russian, color: Color = Lg.colors.ink, showStress: Boolean = LocalShowStress.current)
@Composable fun PronunciationText(ru: String, modifier: Modifier = Modifier, style: TextStyle = Lg.type.label, color: Color = Lg.colors.inkMuted, textAlign: TextAlign? = null)  // English-letter sound of ru under the Russian; draws nothing when the setting is off, the text is blank or has no Cyrillic; hidden from screen readers
@Composable fun SpeakerButton(onClick: () -> Unit, modifier: Modifier = Modifier, playing: Boolean = false, large: Boolean = false, contentDescription: String = "Play")
@Composable fun VerdictSheet(visible: Boolean, correct: Boolean, title: String, detail: String?, onContinue: () -> Unit)
@Composable fun CyrillicKeyboard(onKey: (Char) -> Unit, onBackspace: () -> Unit, onSpace: () -> Unit, modifier: Modifier = Modifier, dimmed: Set<Char> = emptySet())
@Composable fun Voron(mood: VoronMood, modifier: Modifier = Modifier, onTap: (() -> Unit)? = null, interactive: Boolean = true)     // VoronMood: IDLE, TALKING, GLAD, ALERT, ASLEEP. The raven, your handler
@Composable fun MatchboxLabel(unitId: String, modifier: Modifier = Modifier, locked: Boolean = false)
@Composable fun Waveform(level: Float, modifier: Modifier = Modifier, active: Boolean = true)
@Composable fun StreakFlame/Match(count: Int, lit: Boolean, modifier: Modifier = Modifier)
@Composable fun WeekBars(values: List<Int>, goal: Int, modifier: Modifier = Modifier)
@Composable fun LgIconView(icon: LgIcon, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = Lg.colors.ink)
enum class LgIcon { ROUTE, FIELD, ARCHIVE, FILE, BACK, CLOSE, CHECK, LOCK, PLAY, SPEAKER, MIC, RADIO, EYE, KEY, MASK, MATCH, CLOCK, GEAR, SEARCH, BOOK, ARROW, STAR, SHIELD, TRAY, CIPHER, SLOW }
val LocalShowStress: ProvidableCompositionLocal<Boolean>; val LocalShowPronunciation: ProvidableCompositionLocal<Boolean>; val LocalReduceMotion: ProvidableCompositionLocal<Boolean>
```

## Contracts: feature entry points (called by :app)
```kotlin
// home
@Composable fun OnboardingScreen(onDone: () -> Unit); @Composable fun MainScreen(initialTab: Int, navigate: Navigate); @Composable fun MethodsScreen(onBack: () -> Unit); @Composable fun AlbumScreen(onBack); @Composable fun SettingsScreen(onBack)
// session
@Composable fun BriefingScreen(unitId: String, navigate: Navigate, onBack: () -> Unit); @Composable fun SessionScreen(route: Route.Session, navigate: Navigate, onExit: () -> Unit)
@Composable fun DebriefContent(result: SessionResult, reward: SessionReward, onContinue: () -> Unit)   // lives in :core:design so games and field reuse it
// games
CipherHubScreen(navigate, onBack), CipherScreen(groupId, onExit), StationScreen(onExit), TrayScreen(onExit)
// field
InterceptScreen(unitId, onExit), OperationScreen(unitId, onExit), ShadowScreen(unitId: String?, onExit), LegendScreen(navigate, onBack), IslandScreen(islandId, onExit)
// widget
object Widgets { fun install(graph: AppGraph) /* sets onProgressChanged */; suspend fun refresh(context: Context) }; object Reminders { fun schedule(context: Context, settings: AppSettings) }
```
Deep links from widgets: MainActivity intent extra `route` holding a Route encoded with kotlinx.serialization JSON.

## Rules for everyone
- Kotlin official style, no wildcard re-architecture, no TODOs, no placeholder data in shipped screens, no commented-out code. Comments only where the reason is not obvious.
- Only edit files inside the module you own.
- State is hoisted in ViewModels (`viewModel { ... }` factories with `AppGraph.get(application)`); survive rotation; no work on the main thread.
- Accessibility: 48dp targets, content descriptions, text scales to 200 percent without clipping essential content, colour never the only signal.

## Notes from content
- Names, towns and jobs are stored in Cyrillic. `Ru.latin(s: String): String` (engine, readable passport-like transliteration without stress, for example Алексе́й -> Alexei, Соколо́в -> Sokolov, Юлия -> Yulia) supplies `{first}` and `{surname}` in English island lines. `{town}` and `{job}` in English use the `en` field.
- `object IslandText { fun render(line: String, legend: LegendValues, slots: Map<String, String>): String }` in the engine fills built-in slots, island slots and `{g:masculine|feminine}`. `data class LegendValues(first, patronymic, surname, gender, town, townPrep, townGen, job, jobInstr: String)`; build one for Russian and one for English.
- Tray items: drop items whose emoji the device cannot draw (`Paint.hasGlyph`), then deal from the rest.
- Islands i5 and i13 are spoken as a learner of Russian: tag them "As yourself" in the list, the others "In cover".
