# ADR-011 — Admin number reveal is recorded and shown as such

- **Status**: accepted
- **Date**: 2026-12-21
- **Tags**: #privacy #admin #design

## Context

[[ADR-010-caller-number-storage|ADR-010]] makes reveal a privileged read: one instance admin, one event, one clear number. The design audit (finding ADM-06, [`foam/design-audit/REPORT.md`](../design-audit/REPORT.md)) found that nothing keeps a trace of it. The endpoint returns the number and stores nothing (`modules/app/server/api/admin/events/[id]/reveal.post.ts`), and the admin page does not say whether the action is recorded. An admin cannot tell a recorded action from a free one, and an instance cannot answer "who looked at this number".

## Decision

1. **Every reveal is recorded** by the server: which admin, which event, when.
2. **The UI says so before the action.** The confirmation states that the reveal is recorded.
3. **A revealed number is shown as revealed.** The row carries a visible "revealed, recorded" mark next to the clear number.

This amends ADR-010 decision 3; the rest of ADR-010 stands (members cannot reveal, no bulk reveal).

## Alternatives considered

| Alternative | Why rejected |
| ----------- | ------------ |
| Keep reveal unrecorded | A privileged read of personal data with no trace; the product is privacy-first (`DESIGN.md`) |
| Record silently, without telling the admin | The admin cannot predict the consequence of the action; the record should also deter casual use |
| Ask for a typed reason on every reveal | Extra work on a rare action for a small instance; can be added later without breaking this decision |

## Consequences

- **Positive**: Reveal becomes accountable; the admin UI states what happens before it happens.
- **Negative**: One more table and one more thing to retain and purge.
- **Constraint**: Not built yet. The prototype `design/prototypes/admin/05-events.html` shows the dialog and the revealed state; implementation goes through `cda-dev` intake with a PRD. That PRD settles what this note leaves open: where the record is stored, what happens when it cannot be written, how long it is kept, who can read it, and whether the member is told.

## Amendments

### 2026-12-22 — The five open points are settled (PRD-72, issue #72)

Confirmed by the maintainer on 2026-12-22 and built in [#72](https://github.com/chatondearu/nomorecallcenter/issues/72) (server). The "Not built yet" constraint above now holds only for the admin dialog and row mark (issue #82).

| # | Question | Answer |
| - | -------- | ------ |
| 1 | Where is the record stored | Table `number_reveals`: id, admin user id, event id, member user id, prefix, revealed at. No clear number, no hash. Event id has no foreign key, so the record survives the purge of the event; both user ids are set null when the account is deleted. |
| 2 | What happens when it cannot be written | Fail closed. The read and the insert run in one transaction; on failure the endpoint answers an error and no number. |
| 3 | How long it is kept | 12 months (a constant, not configurable), then purged lazily next to the events purge. Longer than the event retention on purpose: the trace outlives the data it protects. |
| 4 | Who can read it | Instance admins only. The events feed gives, per event, the latest reveal: `reveal: { at, by }` with the admin's e-mail. No member endpoint, no log page. |
| 5 | Is the member told | No, not in this version. The landing's privacy section states that an admin can reveal one number and that each reveal is recorded. |

## References

- Maintainer decision 5 of the design audit, part 4 ([`foam/design-audit/REPORT.md`](../design-audit/REPORT.md)), 2026-12-21
- [[ADR-010-caller-number-storage|ADR-010]], [[ADR-009-design-system|ADR-009]]
- [[../prd/PRD-72-shared-list-proposal-and-recorded-reveal|PRD-72]], [[../archive/plans/PLAN-72-recorded-reveal|PLAN-72]]
- `modules/admin/app/pages/events.vue`, `modules/app/server/api/admin/events/[id]/reveal.post.ts`
