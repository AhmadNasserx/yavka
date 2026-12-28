#!/usr/bin/env python3
"""Build content/index.json (CourseIndex) from content/units/*.json.

Usage: python tools/build_index.py [content_dir]

The content directory defaults to content/ next to this script's folder. Stages
always appear, even when no unit files exist for them. Words are listed in unit
order (stage, then order) and keep their order inside each unit.
"""

import json
import sys
from pathlib import Path

# number, English title, Russian title, CEFR level, ILR level (syllabus in docs/content-spec.md)
STAGES = [
    (1, "Arrival", "Прибы\u0301тие", "A1", "0+ to 1"),
    (2, "Cover", "Леге\u0301нда", "A2", "1+"),
    (3, "Contact", "Конта\u0301кт", "B1", "2"),
    (4, "Network", "Сеть", "B2", "2+"),
    (5, "Native ground", "Своя\u0301 земля\u0301", "C1", "3"),
]


def load_units(units_dir: Path) -> list[dict]:
    if not units_dir.is_dir():
        return []
    units = []
    for path in sorted(units_dir.glob("*.json")):
        with path.open(encoding="utf-8") as handle:
            units.append(json.load(handle))
    units.sort(key=lambda unit: (unit["stage"], unit["order"]))
    return units


def unit_summary(unit: dict) -> dict:
    return {
        "id": unit["id"],
        "stage": unit["stage"],
        "order": unit["order"],
        "title": unit["title"],
        "titleRu": unit["titleRu"],
        "goal": unit["goal"],
    }


def build_index(content_dir: Path) -> dict:
    units = load_units(content_dir / "units")
    stages = []
    for number, title, title_ru, cefr, ilr in STAGES:
        stages.append({
            "number": number,
            "title": title,
            "titleRu": title_ru,
            "cefr": cefr,
            "ilr": ilr,
            "units": [unit_summary(u) for u in units if u["stage"] == number],
        })
    words = [word for unit in units for word in unit.get("words", [])]
    return {"stages": stages, "words": words}


def main(argv: list[str]) -> int:
    content_dir = Path(argv[1]) if len(argv) > 1 else Path(__file__).resolve().parent.parent / "content"
    index = build_index(content_dir)
    out = content_dir / "index.json"
    out.write_text(json.dumps(index, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    unit_count = sum(len(stage["units"]) for stage in index["stages"])
    print(f"wrote {out}: {len(index['stages'])} stages, {unit_count} units, {len(index['words'])} words")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
