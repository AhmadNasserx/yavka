"""Checks content/extras/. Usage: python tools/validate_extras.py"""
import json, re, sys, pathlib, collections
ROOT = pathlib.Path(__file__).resolve().parent.parent / "content" / "extras"
V = "аеёиоуыэюяАЕЁИОУЫЭЮЯ"; AC = "\u0301"
ABC = "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ"
RU_SLOTS = {"first", "surname", "town", "townPrep", "townGen", "job", "jobInstr"}
EN_SLOTS = {"first", "surname", "town", "job"}
LEVELS = ["A1", "A2", "B1", "B2", "C1"]
ISLANDS = {"A1": 4, "A2": 3, "B1": 3, "B2": 2, "C1": 2}
G = re.compile(r"\{g:([^{}|]+)\|([^{}|]+)\}")
SLOT = re.compile(r"\{([^{}]*)\}")
errs = []
def e(w, m): errs.append(f"{w}: {m}")
def bare(s): return s.replace(AC, "")
def keys(w, d, want):
    if set(d) != set(want.split()): e(w, f"fields {sorted(d)}, need {sorted(want.split())}")
def ru(w, s):
    if not isinstance(s, str) or not s.strip(): return e(w, "empty Russian text")
    s = SLOT.sub(" ", G.sub(r"\1 \2", s))
    if not re.search("[а-яёА-ЯЁ]", s): e(w, f"no Cyrillic in {s!r}")
    if "\u2014" in s: e(w, "em dash in Russian text")
    marks(w, s)
    for t in re.findall(r"\S+", s):
        if re.search("[a-zA-Z]", t) and re.search("[а-яёА-ЯЁ]", t): e(w, f"mixed Latin/Cyrillic: {t}")
def marks(w, s):
    for t in re.findall(f"[а-яёА-ЯЁ{AC}]+", s):
        n = sum(c in V for c in t); a = t.count(AC); b = bare(t)
        if any(c == AC and (i == 0 or t[i-1] not in V) for i, c in enumerate(t)): e(w, f"stress not on a vowel: {t}")
        if len(b) > 1 and b.isupper(): continue
        if n >= 2 and not a and "ё" not in t.lower(): e(w, f"missing stress: {t}")
        if n == 1 and a: e(w, f"stress on one-vowel word: {t}")
        if a > 1 or (a and "ё" in t.lower()): e(w, f"too many stress marks: {t}")
def en(w, s):
    if not isinstance(s, str) or not s.strip(): return e(w, "empty English text")
    if "\u2014" in s: e(w, "em dash in English text")
    marks(w, s)
def count(w, xs, lo, hi=None):
    hi = hi or lo
    if not lo <= len(xs) <= hi: e(w, f"{len(xs)} entries, need {lo}" + (f" to {hi}" if hi != lo else ""))
def unique(w, xs):
    for x, c in collections.Counter(xs).items():
        if c > 1: e(w, f"duplicate: {bare(x)}")
def pair(w, d): keys(w, d, "ru en"); ru(w, d["ru"]); en(w, d["en"])

def alphabet(d):
    count("alphabet", d["groups"], 6); taught = set(); seen = []; ids = []
    for g in d["groups"]:
        w = f"alphabet {g['id']}"; keys(w, g, "id title strategy letters decode"); en(w, g["title"]); en(w, g["strategy"]); ids.append(g["id"])
        for l in g["letters"]:
            k = f"{w} {l['upper']}"; keys(k, l, "id upper lower translit sound hint words confusable")
            seen.append(l["upper"]); ids.append(l["id"])
            if l["upper"].lower() != l["lower"]: e(k, "upper and lower do not match")
            if not l["translit"]: e(k, "no translit")
            en(k, l["sound"]); en(k, l["hint"]); count(k + " words", l["words"], 2, 3); count(k + " confusable", l["confusable"], 2, 3)
            unique(k + " confusable", l["confusable"])
            if any(len(c) != 1 or c not in ABC or c == l["upper"] for c in l["confusable"]): e(k, "bad confusable letter")
            for x in l["words"]:
                pair(k, x)
                if l["lower"] not in bare(x["ru"]).lower(): e(k, f"word without the letter: {x['ru']}")
        taught |= {l["lower"] for l in g["letters"]}
        count(w + " decode", g["decode"], 10); unique(w + " decode", [x["ru"] for x in g["decode"]])
        for x in g["decode"]:
            pair(w, x); extra = set(bare(x["ru"]).lower()) - taught
            if extra: e(w, f"decode word {x['ru']} uses untaught {''.join(sorted(extra))}")
    unique("alphabet letters", seen); unique("alphabet ids", ids)
    if set(seen) != set(ABC): e("alphabet", f"missing {set(ABC)-set(seen)}, unknown {set(seen)-set(ABC)}")

def legend(d):
    count("names", d["names"], 12); count("towns", d["towns"], 12); count("jobs", d["jobs"], 12); count("islands", d["islands"], 14)
    if collections.Counter(n["gender"] for n in d["names"]) != {"m": 6, "f": 6}: e("names", "need 6 m and 6 f")
    for n in d["names"]:
        w = f"name {bare(n['first'])}"; keys(w, n, "gender first patronymic surname")
        for f in ("first", "patronymic", "surname"): ru(w, n[f])
        if not n["patronymic"].endswith("ч" if n["gender"] == "m" else "на"): e(w, "patronymic does not match gender")
    for t in d["towns"]:
        w = f"town {t['en']}"; keys(w, t, "ru prep gen en"); [ru(w, t[f]) for f in ("ru", "prep", "gen")]; en(w, t["en"])
        if not re.match("во? ", t["prep"]) or not t["gen"].startswith("из "): e(w, "prep needs в, gen needs из")
    for j in d["jobs"]:
        w = f"job {j['en']}"; keys(w, j, "ru en instr"); ru(w, j["ru"]); ru(w, j["instr"]); en(w, j["en"])
    for f, xs in (("names", [n["first"] for n in d["names"]]), ("towns", [t["ru"] for t in d["towns"]]), ("jobs", [j["ru"] for j in d["jobs"]]), ("islands", [i["id"] for i in d["islands"]])): unique(f, xs)
    if collections.Counter(i["cefr"] for i in d["islands"]) != ISLANDS: e("islands", f"levels must be {ISLANDS}")
    for i in d["islands"]:
        w = i["id"]; keys(w, i, "id cefr title titleRu when lines slots"); en(w, i["title"]); ru(w, i["titleRu"]); en(w, i["when"])
        count(w + " lines", i["lines"], 5, 9); own = [s["key"] for s in i["slots"]]; unique(w + " slots", own); own = set(own); used = set()
        if own & RU_SLOTS: e(w, f"slot hides a built-in one: {own & RU_SLOTS}")
        for l in i["lines"]:
            pair(w, l); r = set(SLOT.findall(G.sub("", l["ru"]))); x = set(SLOT.findall(l["en"])); used |= r
            if r - own - RU_SLOTS: e(w, f"unknown slot {r - own - RU_SLOTS} in {l['ru']}")
            if x - own - EN_SLOTS: e(w, f"unknown slot {x - own - EN_SLOTS} in {l['en']}")
            if r & own != x & own: e(w, f"slots differ between languages: {l['en']}")
            if re.search(r"(^|[.!?]\s+)\{(?!first|surname|town\}|g:)", l["ru"]): e(w, f"sentence starts with a lower-case slot: {l['ru']}")
            for t in (l["ru"], l["en"]):
                if re.search(r"[{}]", SLOT.sub("", G.sub("", t))): e(w, f"broken braces: {t}")
        if own - used: e(w, f"slot never used: {own - used}")
        for s in i["slots"]:
            k = f"{w} {s['key']}"; keys(k, s, "key label options"); en(k, s["label"]); count(k, s["options"], 4, 6); unique(k, [o["ru"] for o in s["options"]])
            for o in s["options"]: pair(k, o)

def new_emoji(c):
    if c >= 0x1FA70: return not any(a <= c <= b for a, b in ((0x1FA70, 0x1FA74), (0x1FA78, 0x1FA7A), (0x1FA80, 0x1FA86), (0x1FA90, 0x1FAA8), (0x1FAB0, 0x1FAB6), (0x1FAC0, 0x1FAC2), (0x1FAD0, 0x1FAD6)))
    return c in (0x1F979, 0x1F9CC, 0x1F7F0) or 0x1F6DC <= c <= 0x1F6DF
def tray(d):
    count("tray", d["sets"], 10); unique("tray ids", [s["id"] for s in d["sets"]])
    for s in d["sets"]:
        w = s["id"]; keys(w, s, "id title cefr items"); en(w, s["title"]); count(w, s["items"], 12)
        if s["cefr"] not in LEVELS: e(w, "bad cefr")
        unique(w + " words", [x["ru"] for x in s["items"]]); unique(w + " emoji", [x["emoji"].replace("\ufe0f", "") for x in s["items"]])
        for x in s["items"]:
            keys(w, x, "ru en emoji"); ru(w, x["ru"]); en(w, x["en"]); c = x["emoji"].replace("\ufe0f", "")
            if len(c) != 1 or ord(c) < 0x2300: e(w, f"not a single emoji: {x['emoji']!r}")
            elif new_emoji(ord(c)): e(w, f"emoji newer than Unicode 13: {x['emoji']}")

def survival(d):
    count("survival", d["phrases"], 40); unique("survival", [p["ru"] for p in d["phrases"]])
    for n, p in enumerate(d["phrases"], 1): w = f"survival {n}"; keys(w, p, "ru en when"); ru(w, p["ru"]); en(w, p["en"]); en(w, p["when"])

for f in (alphabet, legend, tray, survival):
    try: f(json.loads((ROOT / f"{f.__name__}.json").read_text(encoding="utf-8")))
    except Exception as x: e(f.__name__, f"cannot read: {type(x).__name__} {x}")
if hasattr(sys.stdout, "reconfigure"): sys.stdout.reconfigure(encoding="utf-8")
print("\n".join(errs) or "No errors.")
sys.exit(bool(errs))
