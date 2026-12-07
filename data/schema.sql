-- SantaOps Nice List ("Santa's list"): synthetic data, SQLite 3.
-- Dates are ISO 8601 text (YYYY-MM-DD). All people, places and IDs are fictional.

PRAGMA foreign_keys = ON;

CREATE TABLE child (
  child_id      TEXT PRIMARY KEY CHECK (child_id GLOB 'CH-[0-9][0-9][0-9][0-9]'),
  display_name  TEXT NOT NULL,
  region        TEXT NOT NULL,
  first_season  INTEGER NOT NULL CHECK (first_season IN (2025, 2026))
);

-- Legacy or alternate IDs. Only rows with status = 'effective' merge two IDs.
-- Intentionally no foreign key on alias_id: it is an ID that is not a canonical child.
CREATE TABLE child_alias (
  alias_id       TEXT PRIMARY KEY,
  canonical_id   TEXT NOT NULL REFERENCES child(child_id),
  status         TEXT NOT NULL CHECK (status IN ('effective', 'proposed')),
  effective_from TEXT,
  decision_ref   TEXT,
  note           TEXT
);

-- child_id may hold a canonical ID or an alias ID (legacy reference, so no foreign key).
CREATE TABLE behaviour_event (
  event_id   TEXT PRIMARY KEY CHECK (event_id GLOB 'BE-[0-9][0-9][0-9][0-9][0-9][0-9]'),
  child_id   TEXT NOT NULL,
  event_date TEXT NOT NULL,
  season     INTEGER NOT NULL,
  category   TEXT NOT NULL CHECK (category IN
             ('kindness','chores','sharing','school_effort','honesty',
              'pranks','tantrum','rule_breaking','cookie_theft','sibling_conflict')),
  points     INTEGER NOT NULL CHECK (points <> 0),
  source     TEXT NOT NULL CHECK (source IN ('elf_observer','school_note','parent_report','self_report')),
  validity   TEXT NOT NULL CHECK (validity IN ('valid','duplicate','retracted','recovered_corrupt')),
  CHECK (season = CAST(substr(event_date, 1, 4) AS INTEGER)),
  CHECK ((category IN ('kindness','chores','sharing','school_effort','honesty') AND points > 0)
      OR (category IN ('pranks','tantrum','rule_breaking','cookie_theft','sibling_conflict') AND points < 0))
);
CREATE INDEX idx_event_child  ON behaviour_event(child_id, season);
CREATE INDEX idx_event_season ON behaviour_event(season, validity);

-- Stored results of past classification runs (provenance of a run, not current truth).
CREATE TABLE classification_snapshot (
  snapshot_id       INTEGER PRIMARY KEY,
  child_id          TEXT NOT NULL REFERENCES child(child_id),
  season            INTEGER NOT NULL,
  algorithm_version TEXT NOT NULL,
  evaluation_date   TEXT NOT NULL,
  score             INTEGER NOT NULL,
  result_nice       INTEGER NOT NULL CHECK (result_nice IN (0, 1)),
  provenance        TEXT NOT NULL,
  UNIQUE (child_id, season, algorithm_version, evaluation_date)
);

CREATE TABLE classification_override (
  override_id    TEXT PRIMARY KEY,
  child_id       TEXT NOT NULL REFERENCES child(child_id),
  decision       TEXT NOT NULL CHECK (decision IN ('nice', 'naughty')),
  approved_by    TEXT NOT NULL,
  approver_role  TEXT NOT NULL,
  approval_ref   TEXT,
  approved_on    TEXT,
  effective_from TEXT NOT NULL,
  effective_to   TEXT,
  status         TEXT NOT NULL CHECK (status IN ('approved', 'rejected', 'revoked')),
  status_changed TEXT,
  note           TEXT
);

-- Chair register of the Nice List Review Board: who may approve overrides, and on which dates (inclusive).
-- valid_to NULL = no end date is set: an acting chair serves until the chair returns.
CREATE TABLE nlrb_chair_term (
  term_id      INTEGER PRIMARY KEY,
  name         TEXT NOT NULL,
  role         TEXT NOT NULL CHECK (role IN ('NLRB chair', 'acting NLRB chair')),
  valid_from   TEXT NOT NULL,
  valid_to     TEXT,
  decision_ref TEXT NOT NULL
);

-- child_id may hold a canonical ID or an alias ID (legacy reference, so no foreign key).
CREATE TABLE letter (
  letter_id        TEXT PRIMARY KEY CHECK (letter_id GLOB 'L-[0-9][0-9][0-9][0-9]-[0-9][0-9][0-9][0-9]'),
  child_id         TEXT NOT NULL,
  received_date    TEXT NOT NULL,
  season           INTEGER NOT NULL,
  kind             TEXT NOT NULL CHECK (kind IN ('full', 'addendum')),
  status           TEXT NOT NULL CHECK (status IN
                   ('accepted','withdrawn','rejected_unvalidated','rejected_late','pending_review')),
  withdrawn_date   TEXT,
  submitted_by     TEXT NOT NULL CHECK (submitted_by IN ('child', 'parent')),
  body             TEXT NOT NULL,
  rejection_reason TEXT,
  CHECK (season = CAST(substr(received_date, 1, 4) AS INTEGER))
);
CREATE INDEX idx_letter_child ON letter(child_id, season);

CREATE TABLE gift (
  gift_id  TEXT PRIMARY KEY CHECK (gift_id GLOB 'G-[0-9][0-9][0-9]'),
  name     TEXT NOT NULL,
  category TEXT NOT NULL,
  class    TEXT NOT NULL CHECK (class IN ('standard', 'premium')),
  active   INTEGER NOT NULL CHECK (active IN (0, 1)),
  note     TEXT
);

CREATE TABLE wish_item (
  wish_id   INTEGER PRIMARY KEY,
  letter_id TEXT NOT NULL REFERENCES letter(letter_id),
  gift_id   TEXT NOT NULL REFERENCES gift(gift_id),
  priority  INTEGER NOT NULL CHECK (priority BETWEEN 1 AND 9),
  quantity  INTEGER NOT NULL CHECK (quantity >= 1)
);
CREATE INDEX idx_wish_letter ON wish_item(letter_id);
CREATE INDEX idx_wish_gift   ON wish_item(gift_id);

CREATE TABLE inventory (
  gift_id       TEXT NOT NULL REFERENCES gift(gift_id),
  snapshot_date TEXT NOT NULL,
  on_hand       INTEGER NOT NULL CHECK (on_hand >= 0),
  reserved      INTEGER NOT NULL CHECK (reserved >= 0),
  quarantined   INTEGER NOT NULL CHECK (quarantined >= 0),
  PRIMARY KEY (gift_id, snapshot_date)
);

CREATE TABLE inbound_shipment (
  shipment_id TEXT PRIMARY KEY CHECK (shipment_id GLOB 'SH-[0-9][0-9]'),
  gift_id     TEXT NOT NULL REFERENCES gift(gift_id),
  qty         INTEGER NOT NULL CHECK (qty > 0),
  eta         TEXT NOT NULL,
  status      TEXT NOT NULL CHECK (status IN ('in_transit', 'received', 'cancelled')),
  supplier    TEXT NOT NULL
);
