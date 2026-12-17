#!/usr/bin/env python3
"""Convert the CC0 Markdown canon from mazza/biblia-arc1911 to app assets."""
import argparse
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--canon", type=Path, required=True, help="Directory containing NN-USFM folders")
    parser.add_argument("--output", type=Path, required=True, help="Output directory for book JSON files")
    parser.add_argument("--plan", type=Path, default=ROOT / "app/src/main/assets/bible/plan.json")
    args = parser.parse_args()
    books = json.loads(args.plan.read_text(encoding="utf-8"))["books"]
    output = {}
    for book in books:
        folders = list(args.canon.glob("*-" + book["id"]))
        if len(folders) != 1:
            raise ValueError("Missing or ambiguous book: " + book["id"])
        files = sorted(folders[0].glob("*.md"), key=lambda path: int(path.stem))
        if len(files) != len(book["verses"]):
            raise ValueError("Incorrect chapter count: " + book["id"])
        chapters = []
        for chapter, path in enumerate(files, 1):
            if int(path.stem) != chapter:
                raise ValueError("Missing chapter: " + str(path))
            entries = re.findall(r"^\*\*(\d+)\*\* (.+)$", path.read_text(encoding="utf-8"), re.M)
            verses = []
            for number, text in entries:
                if int(number) != len(verses) + 1:
                    raise ValueError("Missing verse: " + str(path))
                text = re.sub(r"\[\^[^\]]+\]", "", text).replace("*", "")
                verses.append(re.sub(r"\s+", " ", text).strip())
            if len(verses) != book["verses"][chapter - 1] or not all(verses):
                raise ValueError("Incorrect verse count: " + str(path))
            chapters.append(verses)
        output[book["id"]] = chapters
    args.output.mkdir(parents=True, exist_ok=True)
    for code, chapters in output.items():
        (args.output / (code + ".json")).write_text(
            json.dumps(chapters, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")


if __name__ == "__main__":
    main()
