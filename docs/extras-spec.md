# Extras content specification
Same voice and language rules as `docs/content-spec.md`. All files go in `content/extras/`.

## alphabet.json
`{"groups":[{"id":"g1","title":"Old friends","strategy":"One or two sentences on how to crack this group.","letters":[Letter],"decode":[{"ru":"а́том","en":"atom"}]}]}`
Letter: `{"id":"a","upper":"А","lower":"а","translit":"a","sound":"like a in father","hint":"memory hook","words":[{"ru":"а́том","en":"atom"}],"confusable":["Д","Л"]}` (2 or 3 words, 2 or 3 confusable upper-case letters that look or sound similar).
Six groups covering all 33 letters once, easiest first: look and sound familiar (А К М О Т); false friends (В Е Н Р С У Х); Greek-looking and new shapes with familiar sounds (Б Г Д З И Й Л П Ф); the "yo-yu-ya" vowels and Э Ы (Ё Ю Я Э Ы); hissing and clicking (Ж Ц Ч Ш Щ); the silent agents (Ь Ъ).
`decode`: 10 real Russian words per group, mostly international cognates, spelled only with letters taught so far (groups 1 to that one). For Й, Ы, Ь, Ъ example words contain the letter anywhere.

## legend.json
`{"names":[{"gender":"m","first":"Алексе́й","patronymic":"Ива́нович","surname":"Соколо́в"}], "towns":[{"ru":"Каза́нь","prep":"в Каза́ни","gen":"из Каза́ни","en":"Kazan"}], "jobs":[{"ru":"перево́дчик","en":"translator","instr":"перево́дчиком"}], "islands":[Island]}`
12 names (6 m, 6 f; ordinary invented combinations that do not match a famous person), 12 towns, 12 gender-neutral jobs or jobs usable for either sex.
Island, a rehearsed monologue the learner owns by heart: `{"id":"i1","cefr":"A1","title":"Who I am","titleRu":"Кто я","when":"When someone asks about you.","lines":[{"ru":"Меня́ зову́т {first}.","en":"My name is {first}."}],"slots":[{"key":"drink","label":"Your usual drink","options":[{"ru":"чай без са́хара","en":"tea without sugar"}]}]}`
14 islands from A1 to C1 (4 A1, 3 A2, 3 B1, 2 B2, 2 C1), 5 to 9 lines each. Built-in slots filled by the app: {first} {surname} {town} {townPrep} {townGen} {job} {jobInstr}. Every other slot has 4 to 6 options that fit grammatically in every line where the slot appears. Avoid gender-marked past tense or adjectives about the speaker; if unavoidable write both forms as {g:masculine|feminine}, for example `Я {g:роди́лся|родила́сь} {townPrep}.`

## tray.json (Kim's Game)
`{"sets":[{"id":"t1","title":"Coat pockets","cefr":"A1","items":[{"ru":"ключ","en":"key","emoji":"🔑"}]}]}`
10 sets of 12 concrete, easily pictured nouns, each with one unambiguous single emoji that exists in Unicode 13 or earlier; no repeated emoji inside a set.

## survival.json
`{"phrases":[{"ru":"Повтори́те, пожа́луйста.","en":"Please repeat.","when":"You missed it"}]}` 40 phrases that keep a conversation alive (buying time, asking to slow down, checking meaning, repairing a mistake, agreeing, reacting, leaving gracefully), A1 to C1 order.
