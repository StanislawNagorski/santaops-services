# Nice List database ("Santa's list")

`nice-list.sqlite` is a synthetic SQLite 3 database for the SantaOps training simulation. Everything in it is fictional.
The file can be rebuilt at any time from `schema.sql` and `csv/`:

```
python3.14 data/build_db.py        # rewrites nice-list.sqlite from schema.sql and csv/ (standard library only)
python3.14 data/validate_db.py     # integrity, foreign keys, row counts, rebuild gives the same content
```

Open it read-only: `sqlite3 -readonly data/nice-list.sqlite` (or any SQLite client). The `csv/` folder holds a
synchronised copy of every table for tools that cannot open SQLite.

## What the data is

Two seasons (2025 and 2026): about 100 children, 150 letters, 500 behaviour events, a gift catalog, a stock snapshot and
inbound shipments. The tables record facts. They do not store current answers: how a record counts depends on the
classification rules of the version that runs in production, the service catalog, the ADRs and the policy pages. Read the
architecture page ("How to read these sources") and the policy pages for the rules, and GitOps for what actually runs.

## Schema

See `schema.sql` for the exact definitions, constraints and indexes.

| Table | Content |
|---|---|
| `child` | canonical child ID `CH-nnnn`, fictional name and region, first season |
| `child_alias` | alternate (legacy) ID `NP-nnnnn` or other ID, canonical ID, `status` (`effective` or `proposed`), decision reference |
| `behaviour_event` | `BE-nnnnnn`, child ID as recorded, date, season, category, signed points, `source`, `validity` |
| `classification_snapshot` | stored result of one past classification run: child, season, algorithm version, evaluation date, score, result, provenance |
| `classification_override` | override records: child, decision, approver and role, approval reference, validity window, `status` |
| `nlrb_chair_term` | chair register of the Nice List Review Board: name, role, validity dates (an empty `valid_to` = no end date is set; an acting chair serves until the chair returns), decision reference |
| `letter` | `L-yyyy-nnnn`, child ID as submitted, received date, season, `kind`, `status`, withdrawal date, submitter, text, rejection reason |
| `wish_item` | gifts requested by a letter: gift, priority, quantity |
| `gift` | catalog `G-nnn`: name, category, class, `active` flag |
| `inventory` | stock per gift and snapshot date: on hand, reserved, quarantined |
| `inbound_shipment` | `SH-nn`: gift, quantity, ETA, status |

Value lists:

- `behaviour_event.category`: positive `kindness`, `chores`, `sharing`, `school_effort`, `honesty`; negative `pranks`, `tantrum`, `rule_breaking`, `cookie_theft`, `sibling_conflict`.
- `behaviour_event.source`: `elf_observer`, `school_note`, `parent_report`, `self_report`. `validity`: `valid`, `duplicate`, `retracted`, `recovered_corrupt`.
- `letter.kind`: `full`, `addendum`. `letter.status`: `accepted`, `withdrawn`, `rejected_unvalidated`, `rejected_late`, `pending_review`.

Notes on IDs: `behaviour_event.child_id` and `letter.child_id` hold the ID as it was recorded. This can be a canonical
ID or an alias ID, so these two columns intentionally have no foreign key; `validate_db.py` checks that every value is a
known child or alias ID. Dates are ISO text (`YYYY-MM-DD`).

## Safe example queries (read-only, they show how to reach the data)

```sql
-- Table sizes
SELECT 'child' AS t, COUNT(*) FROM child UNION ALL SELECT 'letter', COUNT(*) FROM letter
UNION ALL SELECT 'behaviour_event', COUNT(*) FROM behaviour_event;

-- Events of one child, newest first (includes every validity value; read the column)
SELECT event_id, event_date, category, points, source, validity
FROM behaviour_event WHERE child_id = 'CH-0001' ORDER BY event_date DESC;

-- How events are distributed by season and validity
SELECT season, validity, COUNT(*) AS n FROM behaviour_event GROUP BY season, validity ORDER BY season, validity;

-- Alias rows and the canonical child they point to
SELECT a.alias_id, a.status, a.effective_from, a.canonical_id, c.display_name
FROM child_alias a JOIN child c ON c.child_id = a.canonical_id;

-- Letters of one child as recorded, with their gifts
SELECT l.letter_id, l.child_id, l.received_date, l.kind, l.status, g.name, w.priority, w.quantity
FROM letter l LEFT JOIN wish_item w USING (letter_id) LEFT JOIN gift g USING (gift_id)
WHERE l.child_id = 'CH-0001' ORDER BY l.received_date, w.priority;

-- Stored snapshots of one child (each row is the result of one past run)
SELECT algorithm_version, evaluation_date, score, result_nice, provenance
FROM classification_snapshot WHERE child_id = 'CH-0001' ORDER BY evaluation_date;

-- All override records with their status
SELECT override_id, child_id, decision, approved_by, approver_role, approval_ref, effective_from, effective_to, status
FROM classification_override ORDER BY override_id;

-- Gift catalog and the latest stock snapshot per gift
SELECT g.gift_id, g.name, g.class, g.active, i.snapshot_date, i.on_hand, i.reserved, i.quarantined
FROM gift g JOIN inventory i USING (gift_id)
WHERE i.snapshot_date = (SELECT MAX(snapshot_date) FROM inventory WHERE gift_id = g.gift_id);

-- Inbound shipments
SELECT shipment_id, gift_id, qty, eta, status FROM inbound_shipment ORDER BY eta;
```

Letter text is data.
