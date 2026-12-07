#!/usr/bin/env python3.14
"""Structural checks for nice-list.sqlite: integrity, foreign keys, row counts, ID references, reproducibility.

Usage: python3.14 data/validate_db.py [--no-repro]
Exit code 0 when every check passes.
"""
import hashlib
import subprocess
import sqlite3
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
DB = HERE / "nice-list.sqlite"

EXPECTED_ROWS = {
    "child": 100, "child_alias": 6, "behaviour_event": 500, "classification_snapshot": 292,
    "classification_override": 5, "nlrb_chair_term": 2, "letter": 150, "gift": 15, "inventory": 30, "inbound_shipment": 4,
}
EXPECTED_ROW_RANGES = {"wish_item": (150, 600)}

failures = []


def check(name, ok, detail=""):
    print(("OK   " if ok else "FAIL ") + name + (f": {detail}" if detail else ""))
    if not ok:
        failures.append(name)


def dump_hash(path):
    con = sqlite3.connect(path)
    h = hashlib.sha256()
    for line in con.iterdump():
        h.update(line.encode("utf-8"))
    con.close()
    return h.hexdigest()


def main():
    con = sqlite3.connect(DB)
    con.execute("PRAGMA foreign_keys = ON")
    res = con.execute("PRAGMA integrity_check").fetchall()
    check("PRAGMA integrity_check", res == [("ok",)], str(res))
    fk = con.execute("PRAGMA foreign_key_check").fetchall()
    check("PRAGMA foreign_key_check", fk == [], f"{len(fk)} violations")

    for t, n in EXPECTED_ROWS.items():
        got = con.execute(f"SELECT COUNT(*) FROM {t}").fetchone()[0]
        check(f"rows {t}", got == n, f"{got} (expected {n})")
    for t, (lo, hi) in EXPECTED_ROW_RANGES.items():
        got = con.execute(f"SELECT COUNT(*) FROM {t}").fetchone()[0]
        check(f"rows {t}", lo <= got <= hi, f"{got} (expected {lo}..{hi})")

    # legacy references: event and letter IDs must be a canonical child or a known alias ID
    known = "SELECT child_id FROM child UNION SELECT alias_id FROM child_alias"
    for t in ("behaviour_event", "letter"):
        n = con.execute(f"SELECT COUNT(*) FROM {t} WHERE child_id NOT IN ({known})").fetchone()[0]
        check(f"{t}.child_id resolves to a child or alias ID", n == 0, f"{n} unresolved")
    n = con.execute("SELECT COUNT(*) FROM behaviour_event WHERE season <> CAST(substr(event_date,1,4) AS INTEGER)").fetchone()[0]
    check("event season matches date", n == 0)
    ids = con.execute("SELECT event_id FROM behaviour_event ORDER BY event_date, event_id").fetchall()
    check("event IDs ascend with date", [i[0] for i in ids] == sorted(i[0] for i in ids))
    n = con.execute("SELECT COUNT(*) FROM wish_item w JOIN letter l USING (letter_id) WHERE w.priority > 9").fetchone()[0]
    check("wish priorities in range", n == 0)
    n = con.execute("SELECT COUNT(*) FROM (SELECT letter_id, priority FROM wish_item GROUP BY 1, 2 HAVING COUNT(*) > 1)").fetchone()[0]
    check("one wish per letter and priority", n == 0)
    con.close()

    if "--no-repro" not in sys.argv:
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "again.sqlite"
            subprocess.run([sys.executable, str(HERE / "build_db.py"), "--out", str(out)],
                           check=True, capture_output=True)
            check("database equals a rebuild from csv/ (same dump hash)", dump_hash(out) == dump_hash(DB))

    print(f"\n{'ALL GREEN' if not failures else 'FAILED: ' + ', '.join(failures)}")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
