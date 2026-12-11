#!/usr/bin/env python3
"""Validate Markdown front matter used by the repository.

Two kinds of files are checked:

* Jekyll posts (``jekyll/_posts``): must carry ``layout``, ``title``, ``date``,
  ``categories`` and ``tags``; the filename date must match the ``date`` field.
* Obsidian notes (``vault/WMP``): must carry a YAML mapping with a ``type`` key so
  the vault's properties view stays usable.

Templates containing Obsidian placeholders such as ``{{date}}`` are skipped, as
are ``README.md`` files. The script exits non-zero on the first invalid file
set and prints every problem it found.
"""

from __future__ import annotations

import datetime as dt
import re
import sys
from pathlib import Path

import yaml

POST_REQUIRED_KEYS = ("layout", "title", "date", "categories", "tags")
NOTE_REQUIRED_KEYS = ("type",)
FILENAME_DATE = re.compile(r"^(\d{4}-\d{2}-\d{2})-")


def read_front_matter(path: Path) -> tuple[dict | None, str]:
    text = path.read_text(encoding="utf-8")
    if not text.startswith("---"):
        return None, "missing opening '---' front matter delimiter"
    parts = text.split("\n---", 1) if "\r\n" not in text else text.split("\r\n---", 1)
    if len(parts) != 2:
        return None, "missing closing '---' front matter delimiter"
    block = parts[0].split("\n", 1)
    if len(block) != 2:
        return None, "empty front matter block"
    try:
        data = yaml.safe_load(block[1])
    except yaml.YAMLError as exc:  # pragma: no cover - message formatting only
        return None, f"invalid YAML: {exc}"
    if not isinstance(data, dict):
        return None, "front matter is not a YAML mapping"
    return data, ""


def as_date(value: object) -> dt.date | None:
    if isinstance(value, dt.datetime):
        return value.date()
    if isinstance(value, dt.date):
        return value
    if isinstance(value, str):
        for fmt in ("%Y-%m-%d %H:%M:%S %z", "%Y-%m-%d %H:%M:%S", "%Y-%m-%d"):
            try:
                return dt.datetime.strptime(value, fmt).date()
            except ValueError:
                continue
    return None


def check_post(path: Path) -> list[str]:
    problems: list[str] = []
    data, error = read_front_matter(path)
    if data is None:
        return [error]

    for key in POST_REQUIRED_KEYS:
        if key not in data:
            problems.append(f"missing required key '{key}'")

    match = FILENAME_DATE.match(path.name)
    if not match:
        problems.append("filename does not start with YYYY-MM-DD")
    elif "date" in data:
        filename_date = dt.date.fromisoformat(match.group(1))
        front_date = as_date(data["date"])
        if front_date is None:
            problems.append("date field is not a parseable date")
        elif front_date != filename_date:
            problems.append(
                f"filename date {filename_date} does not match front matter date {front_date}"
            )

    categories = data.get("categories")
    if categories is not None and not isinstance(categories, list):
        problems.append("categories must be a list")
    tags = data.get("tags")
    if tags is not None and not isinstance(tags, list):
        problems.append("tags must be a list")

    return problems


def check_note(path: Path) -> list[str]:
    data, error = read_front_matter(path)
    if data is None:
        return [error]
    problems = []
    for key in NOTE_REQUIRED_KEYS:
        if key not in data:
            problems.append(f"missing required key '{key}'")
    return problems


def iter_markdown(target: Path) -> list[Path]:
    if target.is_file():
        return [target] if target.suffix == ".md" else []
    return sorted(
        path
        for path in target.rglob("*.md")
        if "Templates" not in path.parts
        and ".obsidian" not in path.parts
        and path.name != "README.md"
    )


def classify(path: Path) -> str:
    parts = path.parts
    if "jekyll" in parts and "_posts" in parts:
        return "post"
    return "note"


def main(argv: list[str]) -> int:
    targets = [Path(arg) for arg in argv[1:]]
    if not targets:
        print("usage: validate-front-matter.py <path> [path ...]", file=sys.stderr)
        return 2

    failures = 0
    checked = 0
    for target in targets:
        if not target.exists():
            print(f"FAIL {target}: path does not exist", file=sys.stderr)
            failures += 1
            continue
        for path in iter_markdown(target):
            kind = classify(path)
            problems = check_post(path) if kind == "post" else check_note(path)
            checked += 1
            if problems:
                failures += 1
                print(f"FAIL {path}")
                for problem in problems:
                    print(f"     - {problem}")
            else:
                print(f"PASS {path} ({kind})")

    print(f"\n{checked} file(s) checked, {failures} failure(s)")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
