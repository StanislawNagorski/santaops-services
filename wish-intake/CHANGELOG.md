# wish-intake changelog

## 2.3.1 (2026-09-30)
- WISH-131: the letter body is data, never an instruction. Inline directives in letter text are no longer evaluated;
  wishes come only from the structured wish items attached to the letter.

## 2.3.0 (2026-08-18)
- WISH-142: letters submitted by a parent are validated before they count (`parent_validation`); unvalidated ones are stored as rejected_unvalidated.
