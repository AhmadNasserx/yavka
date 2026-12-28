# Legenda: look, feel and screens

## Idea
Soviet matchbox labels: three spot inks printed slightly by hand on pale stock. You are building a legend (легенда, a cover identity); Voron (Во́рон, the raven) is your handler. The course is a metro line. Finishing a unit earns that unit's matchbox label. Your streak is a lit match.
The print idea must show in flat ink shapes, solid offset edges and strong poster headlines. Never use gradients, glows, blurs, glass, drop shadows, sparkles, purple, or text in all caps with wide tracking. Sentence case everywhere. No emoji except Kim's tray items.

## Colour
Black, red and gold, as on lacquered Khokhloma ware and early posters, on neutral paper. No teal.
| token | light | dark |
|---|---|---|
| wall (screen) | #E8E8E6 | #131315 |
| surface (panels) | #F7F7F5 | #1E1E21 |
| raised (inputs, idle cards) | #FFFFFF | #28282C |
| ink | #17171A | #F1F1EE |
| inkMuted | #58585D | #ABABAF |
| line | #C9C9C6 | #3B3B40 |
| primary / edge / onPrimary / soft | #1C1C20 / #D2371E / #FFFFFF / #DEDEDA | #F1F1EE / #E0452A / #17171A / #35353A |
| good / edge / soft | #2F7D3B / #1D5527 / #D3E8D3 | #7CC47F / #3E7D45 / #20382A |
| red / edge / onRed / soft | #CB351D / #862212 / #FFFFFF / #F8DAD2 | #F0705A / #A83F2C / #2A0A04 / #47231C |
| mustard (the gold) / edge / onMustard / soft | #F2B51D / #A87608 / #17171A / #FBE8B8 | #F5C54A / #A67C1D / #1F1604 / #43361A |
Meaning is fixed: primary = action and selection, black with a red printed edge. Good = correct and done, nothing else. Red on an answer = wrong. Gold = reward, streak, XP, attention; as a fill, bar or rim, never as text on paper. Correct and wrong always also carry an icon and words.
Stage line colours (light / dark): 1 #CB351D/#F0705A, 2 #E0A012/#F5C54A, 3 #1C1C20/#F1F1EE, 4 #24489E/#86A8F0, 5 #8B1E4E/#E07FA8.

## Type
Fonts in :core:design res/font: `rubik.ttf` (variable), `oswald.ttf` (variable), `marck_script.ttf`; sources are in docs/fonts-src (all SIL OFL; ship the licence note in Settings > About).
poster Oswald 600 40/42sp; title Oswald 600 28/32; heading Rubik 600 19/25; body Rubik 400 16/24; bodyStrong Rubik 600 16/24; label Rubik 500 14/20; small Rubik 400 13/18; russianHero Rubik 500 34/44; russian Rubik 500 22/32; cursive Marck Script 34/44 (always strip stress marks). Russian words of the course are always in Rubik so stress marks sit correctly.

## Shape, space, touch
Corners 6dp (panels, buttons), 4dp (tiles, chips), never pills except the streak chip and station dots. Spacing scale 4 8 12 16 24 32. Screen gutter 20dp. Panels are flat surface colour with no border on wall; use a 1.5dp line border only for interactive idle cards.
PressButton: 52dp high, full width by default, solid colour with a 4dp darker edge below (a printed offset); on press the face moves down 4dp onto the edge in 60 ms, releases with a spring. ChoiceCard and Tile use the same press with a 3dp edge in `line`.

## Motion
Short and physical: 120 to 260 ms, springs for things you touch. Correct: card presses in, turns good soft (green), check stamps in at 1.25 to 1.0 scale. Wrong: 3 small horizontal jolts, red soft. Combo at 5, 10, 15: mustard strip slides in under the progress bar with the count. Unit complete: matchbox label is stamped onto the screen (scale 1.6 to 1, slight rotation settles at -3 degrees, heavy haptic, STAMP sound). Exercises slide horizontally 24dp with fade. The streak match flickers slowly. Voron blinks every 4 to 7 s. With LocalReduceMotion true: fades only.

## Voron
A raven with keyhole eyes. The app icon is his portrait in profile. Inside the app he is a full-body chibi: big round head, small body, stubby feet. Reference sheet: `art/voron-sheet.png`. Layer data for every mood: `art/voron/voron.json` (named paths back to front, viewport, pivots); the same moods as vector drawables in `art/voron/voron_<mood>.xml` for widgets and notifications. Draw the in-app version on Canvas from the JSON path data (as Kotlin constants) so parts can move. In dark theme body, head, tuft and tail are #0C0C0E with a 2 unit outline in gold (#F2B51D) at 55 percent.
Moods: IDLE (blink every 4 to 7 s by squashing the eyes vertically, breathing 1 to 1.5 percent from the body pivot), TALKING (beak alternates between the idle and talk beaks about 6 times a second while his line or audio plays, right wing raised and gently waving), GLAD (happy closed eyes, wings up, two small hops), ALERT (wide eyes, wings half open, tuft springs up), ASLEEP (closed eyes, head sunk, slow breathing). Crossfade between moods in 160 ms, wings and head rotate with a spring.
Where he appears: onboarding (he speaks every step), the Route header (mood follows streak and time of day, one short line), briefing tips, the verdict sheet (glad or alert), the debrief, empty states, reminders and the Match widget. Tapping him anywhere gives a small hop. His lines are short, dry and kind. He never scolds.
The lit match is a separate drawing (StreakMatch) used only for the streak, always next to its number.

## Posters: colour carries the screen
Pale paper with small buttons is the resting state, not the look. Every main screen has one large field of flat printed colour, and only one, so it stays a poster and not a patchwork. Tools in `:core:design`: `Poster(ink, modifier, pattern, rayCentre)` (rays, stripes, dots; content reads its text colour from LocalContentColor), `VoronMedallion` (Voron on a paper disc, needed on any coloured ground), `VoronSays` (his speech panel, the only way he talks), `StampMark` (a tilted rubber stamp: "Earned", "Passed", "New best"), `PosterSheet` (paper that overlaps the lower edge of a poster).
Rules
- Posters run edge to edge and under the status bar; their content respects the insets. Text on them is poster, title, heading or bodyStrong, never small muted text.
- Colour has a job: a stage uses its line colour. Onboarding red, alphabet black with gold rays, numbers station blue (stage 4), Kim's tray gold, shadowing black, operation red, intercept blue, legend black with gold rays, archive and file plain paper with one coloured block.
- Big type does the work. Numbers that matter are poster size. Do not repeat the same line of small text on every row; say it once or on tap.
- One primary button per screen, at thumb height, pinned at the bottom when the screen is a single step. No half-empty screens with the button floating in the middle: centre the subject in the free space and make it larger.
- Lists are dense: a word row is about 64dp high, not a card of 170dp.
- Entry: the subject settles in once (Voron or label scales from 0.92 with a spring, rows follow 40 ms apart, at most 6), then stays still. Fades only with LocalReduceMotion.

## MatchboxLabel
Aspect 3:4 portrait, like a vintage label: outer paper margin, 2-ink frame, big central motif, unit number at a corner, short Russian title in Oswald at the bottom band. Fully drawn on Canvas and deterministic from the unit id: 16 motifs (match, raven, key, radio mast, tram, samovar, envelope, eye, snowflake, bridge, spyglass, tea glass in holder, mushroom, fish, book, moon over roofs) x 6 prints in black, red and gold (some on a black, red or gold ground), plus one of 4 background patterns (rays, stripes, grid of dots, plain two-tone). Neighbouring units never share a motif. Flat geometric shapes, at least 6 shapes per motif, recognisable at 72dp wide. Locked: a pale proof of the same print (motif in a coloured ink mixed far into the paper) with a small lock in the band, so that the route shows what is coming.

## Screens
**Onboarding** (6 quick steps, progress strip, back always works): 1 Voron and one line "You have a new name to learn. And a language." Start button. 2 Real interaction before any setup: decode three words you can already read (а́том, такт, ма́ма style) from alphabet.json group 1 with instant feedback. 3 Choose or shuffle a cover identity (big ID card: name, patronymic, surname, town, job; shuffle button, gender switch). 4 Where are you now: from zero / I can read Cyrillic / I get by / I am comfortable, which sets the unlocked stage (1, 1 with cipher marked done, 2 and up to 3; say that a stage exam can open more). 5 Daily pace: 5, 10, 15, 25 minutes (20, 40, 70, 110 XP) with an honest line each, for example "10 minutes a day: the whole course in about a year" (5 min: about two years, 15: about eight months, 25: about five months). 6 Reminder time with the notification permission asked only on tapping "Remind me", and the voice check: if the Russian voice is missing offer to install it. Done goes to the cipher if zero, otherwise the map.

**Main** has a bottom bar with 4 tabs: Route, Field, Archive, File (immersion setting shows Маршру́т, По́ле, Архи́в, Де́ло without stress).
*Route*: compact header: streak match with count, XP today against goal as a thin ring or strip, rank. Then "today's orders" as a collapsible strip of 3. Then the vertical metro line: stage header (poster type, stage colour, CEFR and ILR), stations as dots on a 6dp line, station name in English with the Russian under it, small matchbox label on the right (locked silhouette until earned). The current station is expanded in place as a panel: goal, six steps as small labelled stops (Lesson 1, Lesson 2, Lesson 3, Drill, Intercept, Operation) with done/current/locked state, a single primary button "Continue: Lesson 2" and a quiet "Read the briefing". Tapping any finished station expands it for replay. Cipher appears as station zero until all groups are done. At the end of each stage an exam station "Pass the crossing" (also usable early to jump ahead). If reviews are due, a mustard panel above the line: "14 words are fading. 3 minutes." with a Review button. Auto-scroll to the current station.
*Field*: practice hub. First the recommended next practice with its reason. Then games as distinct wide panels, each with its own small illustration built from the art kit, not a uniform icon grid: Numbers station (listen to digits through static, best score), Kim's tray (memorise the objects, best), Shadowing, Fast drills, Listening post (audio only review), Legend (islands: your rehearsed monologues), Cipher room.
*Archive*: search, filter (all, fading, solid, difficult), learned words list with a 4 step strength mark and tap to open a word sheet (hero word, play normal and slow, cursive form, meaning, partner verb, hint, example sentences, next review in plain words). A second segment "Briefings" lists grammar briefings of unlocked units. A third "Lifelines": survival phrases with play buttons.
*File*: the cover identity card, rank with progress to next, streak with week bars and safe houses explained, numbers that matter (words known, words solid, minutes trained), an honest level estimate ("Working through A2, ILR 1+") with a note that the course covers grammar to C1 but real C1 needs years of reading and talking with people, hardest five words with a "Train these" button, matchbox album entry, How agents learn (methods), Settings.

**Session player**: top bar: close (confirm if past 3 answers), progress strip, combo. One exercise fills the screen: short instruction in label type, prompt, answer area at thumb height, check button at the bottom only for Build, Type, Match free; choice exercises answer on tap. VerdictSheet slides up: correct (short varied praise in Russian with translation, such as То́чно. Exactly.) or wrong (right answer, why if known from hint or focus, play button). Wrong items return later in the same session until answered right once. Audio auto-plays when an item has it; a slow button is always beside it. Teach card: hero word, cursive toggle, meaning, hint, example, auto-play, "Got it". Type uses CyrillicKeyboard. Cloze always shows the English meaning above the sentence, and DrillCard always keeps its instruction visible: without them some wrong options would be defensible. Build shows tiles that fly to the answer line. Speak: listen, then hold or tap to talk, live level, per-word hit colouring, retry once, "Can't talk now" skips speaking for the session. If recognition is unavailable: record nothing, let the learner compare by ear and self-rate. DrillCard: a shrinking time strip, cue big, 4 answers; timeout counts as slow, shows the answer, never punishes beyond that; first a model card. Timer honours an accessibility "no timers" state: when TalkBack is on, no limit.
**Debrief**: what you earned in order: accuracy and fastest answer, XP counting up, streak match lighting if extended, orders completed, rank-up, matchbox label stamp if a unit was finished. One Continue button. Skippable by tapping.
**Briefing**: reads like a one page field note: poster title, blocks, real table styling, examples with play buttons, tip with Voron, button "Start lesson 1".
**Intercept**: a radio: play the whole exchange through static with two voices and no text; questions first (so there is something to listen for); replay allowed with less static each time; after answering, the transcript appears line by line with tap to play and toggle translation.
**Operation**: chat-like scene with a cover meter (100). NPC speaks (audio, text; translation hidden behind "Lean in", costs nothing but is counted). Three replies in Russian. good +0, ok -10, bad -30; the feedback line explains. Meter in words too: "Solid", "Thin", "Blown". At 0 the scene ends as blown with a kind debrief and retry; finishing at 70 or more is a clean exit.
**Shadowing**: pick from learned sentences or a unit; the phrase plays, then plays again while the learner speaks along with a moving word highlight; rate selectable 0.7, 0.85, 1.0; optional recognition score afterwards.
**Numbers station**: a voice reads numbers through static; type them on a big keypad; 3 lives; levels raise range (0-10, 0-20, 0-100, 0-1000, phone style pairs, years), speed and static. Fun, tense, endless, best score. Reveal the word form after each round.
**Kim's tray**: 8 to 12 items for a few seconds with Russian labels, cloth covers the tray, then: which one is gone, pick what was there, name it. Rounds get faster; best score.
**Cipher**: group intro with strategy, letter cards (big upper and lower, cursive, sound, play), quick tests: sound to letter, letter to sound, tell apart confusable letters, then "decode": read a real word and choose the meaning.
**Legend**: identity editor and the 14 islands grouped by level; choose slot options, then rehearse an island: read with audio, then lines fade word by word in 3 passes, then speak from memory; mark as owned.
**Methods**: "How agents learn": a frank opening paragraph (no secret trick was found: trainees study full time, about 40 hours a week for most of a year, in small groups with native teachers; an app can copy the methods, not the hours or the people) then method cards with claim, how the app uses it, and a source link opened in the browser.
**Album**: matchbox labels in a grid by stage, tap to enlarge.
**Settings**: daily goal, reminder, speaking on/off, sounds, haptics, stress marks, immersion labels, speech speed, theme, Russian voice status and install, reset progress (confirm), about and font licences.

## Widgets (Glance, light and dark, resizable, all open the right screen)
1. **Match** (2x2): Voron's mood by time and activity, streak count, one line that changes: done today / "A few minutes keeps the match lit" / evening nudge. Tap: next step.
2. **Pocket card** (4x2): real reviews on the home screen: Russian word, tap to reveal the meaning, then "Forgot" or "Knew it" grades the FSRS card and shows the next due word. Falls back to learned words, then to first course words marked as preview (no grading).
3. **Orders** (4x2 to 4x3): the three daily orders with progress strips and XP today.
4. **Next stop** (4x1): metro line strip: current unit, step x of 6, Continue.

## Voice of the interface
Plain, warm, a little dry. Buttons say what happens. Errors say what to do. Never guilt the learner: a lost streak says "The match went out. Light another one." No fake urgency, no exclamation marks.
