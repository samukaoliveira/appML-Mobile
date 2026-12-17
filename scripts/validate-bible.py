#!/usr/bin/env python3
"""Validate the bundled ARC 1911 edition and every M'Cheyne reading."""
from collections import Counter
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets/bible"


def require(condition, message):
    if not condition:
        raise ValueError(message)


def main():
    plan = json.loads((ASSETS / "plan.json").read_text(encoding="utf-8"))
    books = plan["books"]
    days = plan["days"]
    require(len(books) == 66 and len(days) == 365, "Expected 66 books and 365 days")
    ids = [book["id"] for book in books]
    require(len(set(ids)) == 66, "Duplicate book IDs")
    expected = {}
    chapters_total = verses_total = 0
    for position, book in enumerate(books):
        code = book["id"]
        require(re.fullmatch(r"[A-Z0-9]+", code), f"Invalid book ID: {code}")
        chapters = json.loads((ASSETS / "arc1911" / (code + ".json")).read_text(encoding="utf-8"))
        require(len(chapters) == len(book["verses"]), f"Chapter count: {code}")
        for chapter, (verses, length) in enumerate(zip(chapters, book["verses"]), 1):
            require(len(verses) == length and length > 0, f"Verse count: {code} {chapter}")
            require(all(isinstance(v, str) and v.strip() and "[^" not in v for v in verses),
                    f"Invalid text: {code} {chapter}")
            chapters_total += 1
            verses_total += length
            for verse in range(1, length + 1):
                expected[(code, chapter, verse)] = 2 if position >= 39 or code == "PSA" else 1
    require(chapters_total == 1189 and verses_total == 31104, "Unexpected edition size")

    actual = Counter()
    for day, passages in enumerate(days, 1):
        require(passages, f"Empty day {day}")
        for p in passages:
            book = books[ids.index(p["book"])]
            chapter, first, last = p["chapter"], p["first"], p["last"]
            require(1 <= chapter <= len(book["verses"]), f"Invalid chapter on day {day}")
            require(1 <= first <= last <= book["verses"][chapter - 1], f"Invalid range on day {day}")
            for verse in range(first, last + 1):
                actual[(p["book"], chapter, verse)] += 1
    require(actual == Counter(expected), "Plan does not cover the edition at the expected frequency")
    print(f"OK: {len(days)} days, {len(books)} books, {chapters_total} chapters, "
          f"{verses_total} verses; OT once, Psalms and NT twice.")


if __name__ == "__main__":
    main()
