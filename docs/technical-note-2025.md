# Technical note: Naughty & Nice stack (2025)
Status: historical. Written for the 2025 season, last touched 2026-01. Superseded in parts; see ADRs and the service catalog.

## Components as they were called in 2025
- Naughty-o-Meter: scoring service, `isGrzeczny(String childID)`; Struts 1.3 action wrapper on Tomcat 7 (since replaced).
- Letterbox: letter intake, XML over SOAP. Later REST.
- Chimney Gate: delivery handoff to reindeer routing; address ("chimney") aliases resolved by a lookup table.
- Elf Census: child directory with numeric IDs `NP-nnnnn`; canonical `CH-nnnn` introduced with the 2025 export.

## Scoring (2025)
All behaviour rows of the year are summed, whatever their source or validity; a child with a sum of zero or more is on the Nice List.
Duplicate children (twins sharing an ID, the same child under an old and a new ID) were handled by hand-written exceptions in the 2025 evaluation script, outside the scorer. They concern the 2025 run only.
Results of the 2025 evaluation (run 2025-12-15) were stored as snapshots and are not recomputed.

## Known limitations (2025)
- Chimney aliases were not resolved by reindeer routing during the December incident (INC-2025-031).
- Households without a chimney are not modelled.
- The 2025 evaluation script holds hard-coded exceptions (tracked as tech debt).
