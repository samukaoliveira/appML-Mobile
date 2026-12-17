#!/usr/bin/env python3
"""Normalize the M’Cheyne data2 chapter/verse schedule to the app plan format."""
import argparse
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
english = ("Genesis|Exodus|Leviticus|Numbers|Deuteronomy|Joshua|Judges|Ruth|1 Samuel|2 Samuel|1 Kings|2 Kings|1 Chronicles|2 Chronicles|Ezra|Nehemiah|Esther|Job|Psalm|Proverbs|Ecclesiastes|Song of Songs|Isaiah|Jeremiah|Lamentations|Ezekiel|Daniel|Hosea|Joel|Amos|Obadiah|Jonah|Micah|Nahum|Habakkuk|Zephaniah|Haggai|Zechariah|Malachi|Matthew|Mark|Luke|John|Acts|Romans|1 Corinthians|2 Corinthians|Galatians|Ephesians|Philippians|Colossians|1 Thessalonians|2 Thessalonians|1 Timothy|2 Timothy|Titus|Philemon|Hebrews|James|1 Peter|2 Peter|1 John|2 John|3 John|Jude|Revelation").split('|')
english = [name.replace("Thessalonians", "Thes") for name in english]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, required=True, help="M’Cheyne mcheyne.json")
    parser.add_argument("--template", type=Path, default=ROOT / "app/src/main/assets/bible/plan.json")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    template = json.loads(args.template.read_text(encoding="utf-8"))
    books = template["books"]
    if len(books) != 66:
        raise ValueError("Expected 66 books in template")
    normalize = lambda s: re.sub(r"[^a-z0-9]", "", s.lower())
    lookup = {normalize(name): book for name, book in zip(english, books)}
    source = json.loads(args.source.read_text(encoding="utf-8"))["data2"]
    if len(source) != 365:
        raise ValueError("Expected 365 days")
    days = []
    for refs in source:
        passages = []
        for ref in refs:
            match = re.fullmatch(r"(.+?)\s+(\d+)(?::(\d+))?(?:-(\d+)(?::(\d+))?)?", ref)
            if not match:
                raise ValueError("Invalid reference: " + ref)
            name, chapter, first, end, last = match.groups()
            book = lookup[normalize(name)]
            chapter = int(chapter)
            if first and not last:
                last, end = end, chapter
            end = int(end or chapter)
            for n in range(chapter, end + 1):
                maximum = book["verses"][n - 1]
                start_verse = int(first) if first and n == chapter else 1
                end_verse = int(last) if last and n == end else maximum
                if not 1 <= start_verse <= end_verse <= maximum:
                    raise ValueError("Invalid verse range: " + ref)
                passages.append({"book": book["id"], "chapter": n,
                                 "first": start_verse, "last": end_verse})
        days.append(passages)
    template["days"] = days
    args.output.write_text(json.dumps(template, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")


if __name__ == "__main__":
    main()
