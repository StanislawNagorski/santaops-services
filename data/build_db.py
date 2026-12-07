#!/usr/bin/env python3.14
"""Rebuild nice-list.sqlite from schema.sql and csv/*.csv. Standard library only, same input gives the same content.

Usage: python3.14 data/build_db.py [--out PATH]
"""
import argparse
import csv
import sqlite3
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
# parents before children (foreign keys)
TABLES = ["child", "child_alias", "behaviour_event", "classification_snapshot", "classification_override",
          "nlrb_chair_term", "letter", "gift", "wish_item", "inventory", "inbound_shipment"]


def build(out):
    out.unlink(missing_ok=True)
    con = sqlite3.connect(out)
    con.executescript((HERE / "schema.sql").read_text(encoding="utf-8"))
    for table in TABLES:
        with open(HERE / "csv" / f"{table}.csv", encoding="utf-8", newline="") as fh:
            head, *rows = csv.reader(fh)
        marks = ",".join("?" * len(head))
        con.executemany(f"INSERT INTO {table} ({','.join(head)}) VALUES ({marks})",
                        [[None if v == "" else v for v in row] for row in rows])   # an empty cell is NULL
    con.commit()
    con.close()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=str(HERE / "nice-list.sqlite"))
    out = Path(ap.parse_args().out)
    build(out)
    print(f"wrote {out}")


if __name__ == "__main__":
    sys.exit(main())
