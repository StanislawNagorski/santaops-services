# nice-score changelog

## 2.2.0-rc1 (2026-11-18, main, not released to production)
- NICE-250: `parent_report` events count with weight `parent_report_weight` (default 1.0; dev uses 0.5).

## 2.1.0 (2026-10-27)
- REG-88 / INC-2026-044: events under an alias were counted twice; each row is now counted once per canonical child.
- Regression test for alias resolution added.

## 2.0.0 (2026-07-08)
- NICE-101: scoring v2 (policy NP-2026): alias resolution, per-category cap, validity filter, self reports ignored, overrides.
- Engine selectable with `nice_score.engine` (v1 | v2).

## 1.8.2 (2025-11-20)
- Reject malformed child ids instead of scoring them.

## 1.8.0 (2025-03-10)
- Naughty-o-Meter rules as of the 2025 season.
