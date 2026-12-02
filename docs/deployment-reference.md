# Which code runs where

1. Look at the GitOps repo, `environments/<env>`: it names the tag (and config/flags) deployed to that environment.
2. Read the code and tests at that tag in this repo. Branch `main` is not the answer unless GitOps points at it.
3. Apply the flags of that environment on top of the code defaults (for nice-score: `nice_score.engine`, `nice_threshold`, `parent_report_weight`).
4. Release notes, ticket states and changelogs describe intent and history; deployment time is the GitOps commit.

Effective dates of a business rule (policy page, ADR) and deployment dates of the code implementing it are different things.
