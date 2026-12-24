#!/usr/bin/env python3
"""
Review and export opt-in community suggestions from Cloudflare D1 (lekhani-suggestions).

Read-only by default — never modifies D1 or lekhani-engine unless explicitly instructed.

Usage:
    # Pull pending suggestions with >= 2 votes and print a review table
    python3 scripts/review_contributions.py --min-votes 2

    # Export sanitized pending suggestions for manual approval
    python3 scripts/review_contributions.py --min-votes 1 --out pending_review.json

    # Mark reviewed IDs in D1 as approved or rejected
    python3 scripts/review_contributions.py --approve-ids 1,2,3
    python3 scripts/review_contributions.py --reject-ids 4,5
"""

from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
import unicodedata
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CLOUDFLARE_DIR = ROOT / "cloudflare"
DB_NAME = "lekhani-suggestions"

BENGALI_RE = re.compile(r"^[\u0980-\u09E5\u09F0-\u09FF]{2,32}$")
LATIN_KEY_RE = re.compile(r"^[a-zA-Z'+\-]{3,32}$")
ALLOWED_KINDS = {"override", "typo_fix", "missing_word", "shorthand", "word_bigram"}


def nfc(val: str) -> str:
    return unicodedata.normalize("NFC", val.strip())


def is_valid_row(row: dict) -> bool:
    kind = row.get("kind", "")
    src = nfc(str(row.get("source_key", "")))
    bn = nfc(str(row.get("target_bn", "")))
    if kind not in ALLOWED_KINDS or not BENGALI_RE.match(bn):
        return False
    if kind == "missing_word":
        return src == ""
    if kind == "word_bigram":
        return bool(BENGALI_RE.match(src))
    return bool(LATIN_KEY_RE.match(src))


def d1_execute(sql: str) -> list[dict]:
    cmd = [
        "npx",
        "wrangler",
        "d1",
        "execute",
        DB_NAME,
        "--remote",
        "--json",
        "--command",
        sql,
    ]
    proc = subprocess.run(cmd, cwd=CLOUDFLARE_DIR, capture_output=True, text=True)
    if proc.returncode != 0:
        sys.stderr.write(f"wrangler failed:\n{proc.stderr or proc.stdout}\n")
        raise SystemExit(proc.returncode)
    payload = json.loads(proc.stdout)
    if isinstance(payload, list) and payload and "results" in payload[0]:
        return payload[0]["results"]
    return []


def parse_ids(raw: str) -> list[int]:
    ids = []
    for part in raw.split(","):
        part = part.strip()
        if not part:
            continue
        val = int(part)
        if val <= 0:
            raise ValueError(f"Invalid ID: {val}")
        ids.append(val)
    return sorted(set(ids))


def update_status(ids: list[int], status: str) -> None:
    if status not in {"approved", "rejected"}:
        raise ValueError(f"Unsupported status: {status}")
    id_list = ", ".join(str(i) for i in ids)
    sql = f"UPDATE community_suggestions SET status = '{status}' WHERE id IN ({id_list});"
    d1_execute(sql)
    print(f"Marked {len(ids)} row(s) as '{status}': {id_list}")


def main() -> int:
    parser = argparse.ArgumentParser(description="Review Lekhani D1 community suggestions")
    parser.add_argument("--min-votes", type=int, default=2, help="Minimum vote_count to display")
    parser.add_argument("--kind", choices=sorted(ALLOWED_KINDS), default=None)
    parser.add_argument("--limit", type=int, default=200)
    parser.add_argument("--out", type=Path, default=None, help="Optional JSON export path")
    parser.add_argument("--approve-ids", type=str, default=None, help="Comma-separated IDs to mark approved")
    parser.add_argument("--reject-ids", type=str, default=None, help="Comma-separated IDs to mark rejected")
    args = parser.parse_args()

    if args.approve_ids:
        update_status(parse_ids(args.approve_ids), "approved")
        return 0
    if args.reject_ids:
        update_status(parse_ids(args.reject_ids), "rejected")
        return 0

    where = [f"status = 'pending'", f"vote_count >= {max(1, args.min_votes)}"]
    if args.kind:
        where.append(f"kind = '{args.kind}'")
    limit = max(1, min(500, args.limit))
    sql = (
        "SELECT id, kind, source_key, target_bn, layout_hint, vote_count "
        f"FROM community_suggestions WHERE {' AND '.join(where)} "
        f"ORDER BY vote_count DESC, id ASC LIMIT {limit};"
    )

    rows = d1_execute(sql)
    valid = [r for r in rows if is_valid_row(r)]
    dropped = len(rows) - len(valid)

    grouped: dict[str, list[dict]] = defaultdict(list)
    for r in valid:
        grouped[r["kind"]].append(r)

    print(f"Pending suggestions (min_votes>={args.min_votes}): {len(valid)} valid, {dropped} dropped by local check")
    for kind in ("override", "typo_fix", "shorthand", "missing_word", "word_bigram"):
        items = grouped.get(kind, [])
        if not items:
            continue
        print(f"\n[{kind}] ({len(items)})")
        for r in items:
            mapping = r["target_bn"] if kind == "missing_word" else f"{r['source_key']} -> {r['target_bn']}"
            print(f"  #{r['id']:<5} votes={r['vote_count']:<4} layout={r.get('layout_hint', 'UNKNOWN'):<12} {mapping}")

    if args.out:
        export = {
            "schemaVersion": 1,
            "count": len(valid),
            "suggestions": valid,
        }
        args.out.write_text(json.dumps(export, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(f"\nExported {len(valid)} validated suggestion(s) to {args.out}")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
