"""Checks the course files. Usage: python tools/validate_content.py [unit ids...]"""
import json, re, sys, pathlib, collections
sys.stdout.reconfigure(encoding="utf-8")
ROOT = pathlib.Path(__file__).resolve().parent.parent / "content"
V = "аеёиоуыэюяАЕЁИОУЫЭЮЯ"; AC = "\u0301"
POS = {"noun","verb","adj","adv","pron","num","prep","conj","part","phrase"}
errs = []
def e(w, m): errs.append(f"{w}: {m}")
def ru(w, s, need=True):
    if not isinstance(s, str) or not s.strip(): return e(w, "empty Russian text")
    if need and not re.search("[а-яёА-ЯЁ]", s): e(w, f"no Cyrillic in {s!r}")
    if "\u2014" in s and w.count("w"): pass
    for t in re.findall(f"[а-яёА-ЯЁ{AC}]+", s):
        n = sum(c in V for c in t); a = t.count(AC); bare = t.replace(AC, "")
        if a and any(t[i] == AC and (i == 0 or t[i-1] not in V) for i in range(len(t))): e(w, f"stress not on a vowel: {t}")
        if len(bare) > 1 and bare.isupper(): continue
        if n >= 2 and a == 0 and "ё" not in t.lower(): e(w, f"missing stress: {t}")
        if n == 1 and a: e(w, f"stress on one-vowel word: {t}")
        if a > 1: e(w, f"two stress marks: {t}")
    for t in re.findall(r"\S+", s):
        if re.search("[a-zA-Z]", t) and re.search("[а-яёА-ЯЁ]", t): e(w, f"mixed Latin/Cyrillic: {t}")
def en(w, s):
    if not isinstance(s, str) or not s.strip(): return e(w, "empty English text")
    if "\u2014" in s: e(w, "em dash in English text")
def norm(s): return re.sub(r"[^\w ]", "", s.replace(AC, "").lower().replace("ё", "е")).strip()
def distinct(w, ans, ds, n):
    if not isinstance(ds, list) or len(ds) != n: return e(w, f"need {n} distractors")
    for d in ds: ru(w, d)
    if len({norm(x) for x in [ans, *ds]}) != n + 1: e(w, f"options not distinct: {ans} / {ds}")
def unit(p):
    u = json.loads(p.read_text(encoding="utf-8")); i = p.stem
    if u["id"] != i: e(i, "id does not match file name")
    if u["stage"] != int(i[1]) or u["order"] != int(i[3:]): e(i, "stage/order wrong")
    en(i, u["title"]); ru(i, u["titleRu"]); en(i, u["goal"])
    B = u["briefing"]["blocks"]; en(i, u["briefing"]["title"])
    if not 4 <= len(B) <= 7: e(i, "briefing needs 4-7 blocks")
    k = collections.Counter(b["kind"] for b in B)
    if not (k["table"] or k["example"] >= 2): e(i, "briefing needs a table or two examples")
    if not k["tip"]: e(i, "briefing needs a tip")
    for b in B:
        if b["kind"] in ("text", "tip"): en(i, b["text"])
        elif b["kind"] == "example": ru(i, b["ru"]); en(i, b["en"])
        elif b["kind"] == "table":
            if len({len(r) for r in b["rows"]}) != 1: e(i, "ragged table")
            for r in b["rows"]:
                for c in r:
                    if re.search("[а-яё]", c): ru(i, c)
        else: e(i, f"bad block kind {b['kind']}")
    if len(u["words"]) != 24: e(i, f"{len(u['words'])} words, need 24")
    for n, w in enumerate(u["words"], 1):
        k = f"{i}w{n:02d}"
        if w["id"] != k: e(k, f"id is {w['id']}")
        ru(k, w["ru"]); en(k, w["en"])
        if w["pos"] not in POS: e(k, f"bad pos {w['pos']}")
        if w["pos"] == "noun" and w.get("gender") not in ("m","f","n","pl"): e(k, "noun without gender")
        if w.get("pair"): ru(k, w["pair"])
        if w.get("hint"): en(k, w["hint"])
    for f in ("ru", "en"):
        for x, c in collections.Counter(norm(w[f]) for w in u["words"]).items():
            if c > 1: e(i, f"duplicate word {f}: {x}")
    if sum(bool(w.get("hint")) for w in u["words"]) < 12: e(i, "fewer than 12 hints")
    if len(u["sentences"]) != 12: e(i, f"{len(u['sentences'])} sentences, need 12")
    for n, s in enumerate(u["sentences"], 1):
        k = f"{i}s{n:02d}"
        if s["id"] != k: e(k, f"id is {s['id']}")
        ru(k, s["ru"]); en(k, s["en"])
        if not re.search(rf"(?<![\w{AC}-]){re.escape(s['focus'])}(?![\w{AC}-])", s["ru"]): e(k, f"focus {s['focus']!r} not a whole token of the sentence")
        distinct(k, s["focus"], s["distractors"], 3)
    if len(u["drills"]) != 2: e(i, "need 2 drills")
    for n, d in enumerate(u["drills"], 1):
        k = f"{i}d{n}"
        if d["id"] != k: e(k, f"id is {d['id']}")
        if d["kind"] not in ("substitution","transformation","response"): e(k, "bad kind")
        en(k, d["instruction"]); ru(k, d["model"]["cue"], False); ru(k, d["model"]["answer"])
        if len(d["items"]) != 6: e(k, "need 6 items")
        for it in d["items"]:
            ru(k, it["cue"], False); ru(k, it["answer"]); distinct(k, it["answer"], it["distractors"], 3)
    t = u["intercept"]; k = f"{i}i"
    if t["id"] != k: e(k, "bad id")
    en(k, t["title"]); en(k, t["setting"])
    if not 6 <= len(t["lines"]) <= 9: e(k, "need 6-9 lines")
    for l in t["lines"]: ru(k, l["ru"]); en(k, l["en"]); ru(k, l["speaker"])
    if len(t["questions"]) != 3: e(k, "need 3 questions")
    for q in t["questions"]:
        en(k, q["q"])
        if len(set(q["choices"])) != 3 or q["answer"] not in (0,1,2): e(k, "need 3 choices and answer 0-2")
    if len({q["answer"] for q in t["questions"]}) == 1: e(k, "answer index never varies")
    o = u["operation"]; k = f"{i}o"
    if o["id"] != k: e(k, "bad id")
    for f in ("title", "setting", "brief"): en(k, o[f])
    ru(k, o["npc"]["name"]); en(k, o["npc"]["role"])
    N = {n["id"]: n for n in o["nodes"]}
    if not 6 <= len(N) <= 7 or len(N) != len(o["nodes"]): e(k, "need 6-7 unique nodes")
    branch = False; order = set()
    for n in o["nodes"]:
        ru(k, n["ru"]); en(k, n["en"]); r = n["replies"]
        if sorted(x["quality"] for x in r) != ["bad","good","ok"]: e(k, f"{n['id']}: need one good, one ok, one bad")
        order.add(tuple(x["quality"] for x in r)); branch |= len({x["next"] for x in r}) > 1
        for x in r:
            ru(k, x["ru"]); en(k, x["en"]); en(k, x["feedback"])
            if x["next"] != "END" and x["next"] not in N: e(k, f"next {x['next']} missing")
    if len(order) < 3: e(k, "vary the order of good/ok/bad")
    if not branch: e(k, "no branching reply")
    seen, st = set(), [o["start"]]
    while st:
        c = st.pop()
        if c in seen or c not in N: continue
        seen.add(c); st += [x["next"] for x in N[c]["replies"]]
    if seen != set(N): e(k, f"unreachable nodes {set(N)-seen}")
    col, done = {}, set()
    def cyc(c):
        if c == "END" or c in done or c not in N: return False
        if col.get(c): return True
        col[c] = 1; r = any(cyc(x["next"]) for x in N[c]["replies"]); col[c] = 0; done.add(c); return r
    if cyc(o["start"]): e(k, "operation has a loop")
    return u
sel = sys.argv[1:]; words = collections.defaultdict(list); n = 0
for p in sorted((ROOT / "units").glob("*.json")):
    if sel and p.stem not in sel: continue
    try: u = unit(p); n += 1
    except Exception as x: e(p.stem, f"cannot read: {type(x).__name__} {x}"); continue
    for w in u["words"]: words[norm(w["ru"])].append(w["id"])
print("\n".join(errs) or "No errors.")
if not sel:
    d = {k: v for k, v in words.items() if len(v) > 1}
    print(f"{n} units, {len(words)} distinct words, {len(d)} repeated:", "; ".join(f"{k} {','.join(v)}" for k, v in sorted(d.items())))
sys.exit(bool(errs))
