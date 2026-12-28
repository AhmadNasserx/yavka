# Course content specification

The course is 48 units in 5 stages. One UTF-8 JSON file per unit: `content/units/s<stage>u<two digits>.json`
(for example `content/units/s1u01.json`). Validate with `python tools/validate_content.py s1u01 s1u02` (no arguments = everything).

## Voice
The learner is a trainee building a "legend" (легенда, a cover identity) and learning to pass as a local. Scenes are
light tradecraft: blending in, noticing details, keeping a story straight, meeting a contact in a café. Keep it warm, witty and
grown-up. No violence, weapons, real agencies acting, real living people, current wars or party politics, no stereotypes, no
mocking of anyone. English is plain, concrete, sentence case, no exclamation-mark hype, no emoji. Never use em dashes.

## Language rules (strict)
- Contemporary standard Russian, natural, something a native speaker would really say. Accuracy beats cleverness: if unsure, choose another word.
- Every Russian word with two or more vowels carries a stress mark: U+0301 straight after the stressed vowel (`приве́т`), unless it contains ё (`ребёнок`). Words with one vowel carry none. ALL-CAPS abbreviations carry none. Always write ё where it belongs. Applies to every `ru` field, answers, distractors, model lines and Russian inside briefing rows and `ru` fields.
- Stress must be right for that exact form (`окно́`, pl. `о́кна`; `рука́`, acc. `ру́ку`). Preposition-stress idioms (`на́ дом`) only if really needed.
- Nouns in nominative singular (or plural-only), verbs as infinitive. For verbs with a useful partner give `pair`.
- Sentences use mostly words from this unit and earlier, plus the unit's grammar. Stage 1: 2 to 6 words; stage 2: 4 to 8; stage 3: 6 to 11; stage 4: 8 to 14; stage 5: 9 to 18.
- Distractors are plausible but clearly wrong in that context. If two options could both be correct, change one. Check each one.

## Unit schema
```json
{
  "id": "s1u01", "stage": 1, "order": 1,
  "title": "First contact", "titleRu": "Пе́рвый конта́кт",
  "goal": "Greet people, give your name and choose between ты and вы.",
  "briefing": {
    "title": "Why Russian skips 'am' and 'is'",
    "blocks": [
      {"kind": "text", "text": "One short paragraph."},
      {"kind": "example", "ru": "Я Анто́н.", "en": "I am Anton."},
      {"kind": "table", "rows": [["", "singular", "plural"], ["1st", "я", "мы"]]},
      {"kind": "tip", "text": "A field tip that is actually useful."}
    ]
  },
  "words": [
    {"id": "s1u01w01", "ru": "приве́т", "en": "hi", "pos": "phrase", "hint": "Memory hook or usage note, optional", "gender": null, "pair": null}
  ],
  "sentences": [
    {"id": "s1u01s01", "ru": "Меня́ зову́т А́нна.", "en": "My name is Anna.", "focus": "Меня́", "distractors": ["Я", "Мне", "Мной"]}
  ],
  "drills": [
    {"id": "s1u01d1", "kind": "substitution", "instruction": "Swap in the new person.",
     "model": {"cue": "Анто́н", "answer": "Э́то Анто́н."},
     "items": [{"cue": "А́нна", "answer": "Э́то А́нна.", "distractors": ["Я А́нна.", "Ты А́нна.", "Вы А́нна."]}]}
  ],
  "intercept": {
    "id": "s1u01i", "title": "Platform four", "setting": "Two strangers meet at a station.",
    "lines": [{"speaker": "А", "ru": "Приве́т! Ты И́ра?", "en": "Hi! Are you Ira?"}],
    "questions": [{"q": "What does the first speaker want to know?", "choices": ["Her name", "The time", "The platform"], "answer": 0}]
  },
  "operation": {
    "id": "s1u01o", "title": "The new neighbour", "setting": "Stairwell, 7 p.m.",
    "brief": "Your neighbour is curious. Be friendly, give your cover name, reveal nothing else.",
    "npc": {"name": "Тама́ра Петро́вна", "role": "Neighbour"},
    "start": "n1",
    "nodes": [
      {"id": "n1", "ru": "Здра́вствуйте! Вы наш но́вый сосе́д?", "en": "Hello! Are you our new neighbour?",
       "replies": [
         {"ru": "Здра́вствуйте! Да, я ваш сосе́д.", "en": "Hello! Yes, I am your neighbour.", "quality": "good", "feedback": "Polite form matches hers.", "next": "n2"},
         {"ru": "Приве́т! Да.", "en": "Hi! Yes.", "quality": "ok", "feedback": "Understood, but too casual for an older stranger.", "next": "n2"},
         {"ru": "Нет, я не сосе́д.", "en": "No, I am not a neighbour.", "quality": "bad", "feedback": "She just saw you with keys. Suspicious.", "next": "n2"}
       ]}
    ]
  }
}
```

Counts per unit: briefing 4 to 7 blocks (at least one table or two examples, at least one tip); exactly 24 words; exactly 12 sentences;
exactly 2 drills with 6 items each; intercept 6 to 9 lines and exactly 3 questions with 3 choices (vary the answer index);
operation 6 or 7 nodes with exactly 3 replies each (one good, one ok, one bad, in varied order); the last replies use `"next": "END"`. Every node must be reachable; include at least one branch where a reply leads somewhere different.

- `pos`: noun, verb, adj, adv, pron, num, prep, conj, part, phrase. `gender` for nouns: m, f, n, pl; otherwise null. `pair` is the aspect partner.
- `focus` is one exact token (or exact multi-word chunk) of `ru` without surrounding punctuation, and should test the unit's grammar. `distractors`: exactly 3, same capitalisation as focus.
- Drill `kind`: substitution, transformation or response. These are spoken-speed drills: answers short (stage 1-2 up to 7 words). Distractors are full alternative answers showing typical mistakes (wrong case, aspect, agreement).
- Bad replies are linguistically valid Russian that is wrong for register, meaning or cover story, or show a typical learner error that the feedback explains.
- `hint` on at least half the words: cognate, root link, usage or a memorable image. Never invent false etymology; if it is only a memory trick, phrase it as one ("Think of ...").
- The male-default first person is fine in stage 1; where a past tense or adjective depends on the learner's gender, prefer wording that avoids it in operation replies.

## Syllabus (topic / grammar)
Stage 1 "Arrival" / "Прибы́тие", A1, ILR 0+ to 1
1. First contact: greetings, names / no present "to be", personal pronouns, ты and вы
2. Papers: nationality, job, documents / noun gender, это, мой and твой
3. The city block: places, where things are / где, в and на + prepositional
4. The café: ordering food and drink / accusative (inanimate), хочу, можно
5. Counting out: numbers 0 to 100, prices, shopping / сколько, рубль-рубля-рублей
6. Daily pattern: routine, days, telling time / present tense, both conjugations
7. Family file: relatives, ages / у меня есть, нет + genitive, possessives
8. The flat: rooms, objects, colours / adjective agreement, nominative plural
9. On the move: transport, directions / идти and ехать, куда + accusative
10. Yesterday: past events, weather / past tense, time words
Stage 2 "Cover" / "Легéнда" (write Леге́нда), A2, ILR 1+
1. Tomorrow's plan: hobbies, plans / future with буду and perfective future
2. Done or doing: errands, results / aspect basics
3. The market: quantities, food / genitive plural, много, мало, без
4. A cough and a cover story: body, health / у меня болит, dative with нужно, надо, нравится
5. The call: phone, messages / dative recipients, verbs of communication
6. Known associates: people, company, tools / instrumental, с + instrumental, prepositions над, под, между
7. Back and forth: regular trips / ходить, ездить versus идти, ехать
8. Description of a stranger: clothes, looks / animate accusative, comparatives
9. Night train: tickets, hotel, dates / ordinals, dates in genitive, с ... до
10. Come over: invitations, holidays / imperative, давай, нельзя
Stage 3 "Contact" / "Конта́кт", B1, ILR 2
1. Entry and exit: moving through a city / prefixed motion verbs
2. Character reference: personality / который clauses in all cases
3. The office: work, meetings / instrumental predicates, reflexive verbs
4. If I were you: advice, hypotheticals / conditional with бы
5. Heard it on the radio: news, media / reported speech, ли
6. The archive: history, biography / years and centuries, passive with -ся
7. Window number six: bureaucracy, documents / чтобы clauses, requests
8. Under the surface: feelings, relationships / verbs that govern cases, dative experiencer
9. The dacha: nature, seasons, village / superlatives, genitive prepositions
10. Signal lost: phones, internet, faults / aspect with negation and imperatives
Stage 4 "Network" / "Сеть", B2, ILR 2+
1. The witness: describing people and events / active participles
2. The sealed room: results, states / passive participles, short forms
3. Without looking up: simultaneous action / verbal adverbs (gerunds)
4. The negotiation: persuading, conceding / хотя, несмотря на, conditions with при условии
5. Follow the money: economy, business / verbs of change, percentages, на and в with amounts
6. Rules of the house: law, society, institutions / impersonal and official constructions
7. Between acts: film, books, theatre / word formation, abstract nouns
8. Shades of a verb: precise actions / prefixes пере-, до-, про-, за-, раз-
9. Off the record: colloquial speech, idioms / particles же, ведь, -то, уж, вот
10. Field report: science, environment, data / declension of numerals, cause and effect
Stage 5 "Native ground" / "Своя́ земля́", C1, ILR 3
1. Two registers: official versus everyday / register shifting, synonyms by style
2. Winged words: proverbs, well-known allusions / fixed expressions and how they are bent
3. What they didn't say: irony, understatement, diminutives / expressive suffixes, intonation
4. The case for: debate and rhetoric / connectors, concession, emphasis by word order
5. Analyst's desk: analytical prose / nominalisation, complex cases, collocations
6. Group chat: slang, internet speech / youth vocabulary, clipping, when not to use it
7. The reading room: literary prose / bookish vocabulary, participial chains, inversion
8. The debrief: nuance, hedging, long answers / modality, indirectness, extended monologue
