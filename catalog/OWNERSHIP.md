# Ownership rules

1. `catalog.yaml` is the single record of service ownership. Changes need an ADR or a catalog PR approved by both teams.
2. A ticket can sit in any team's board or be assigned to any person. That says who was asked to look at it, not who owns the service.
3. Team membership of a developer does not make the team the owner of everything that developer once wrote.
4. After a transfer the previous owner is listed under `previous_owner` for history and keeps no on-call duty.
5. Release execution for `nice-score` and `gift-handover` production deployments (patch and config releases) may be done by the contracted delivery partner on an approved change record. This does not change ownership.
