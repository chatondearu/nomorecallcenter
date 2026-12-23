# PRD-72 — Propose to the shared list, recorded reveal

- **Status**: approved
- **GitHub**: [#72](https://github.com/chatondearu/nomorecallcenter/issues/72) (recorded reveal), [#78](https://github.com/chatondearu/nomorecallcenter/issues/78) (propose action) · epic [#68](https://github.com/chatondearu/nomorecallcenter/issues/68)
- **Date**: 2026-12-22
- **Tags**: #product #privacy #admin #android

Two behaviours the design audit decided to add (part 4, decisions 3 and 5). They are in one PRD because the hand-off groups them; they share no code and ship as two issues.

## Problem

**Propose.** The admin has a moderation queue, and the server accepts proposals (`POST /api/proposals`), but no screen of the app sends one: PRD-41 dropped "propose" from the rule form. The queue has no in-product source.

**Reveal.** ADR-010 lets an instance admin read one clear caller number. The endpoint returns it and stores nothing (`modules/app/server/api/admin/events/[id]/reveal.post.ts`). An instance cannot answer "who looked at this number" (ADM-06). ADR-011 decided that every reveal is recorded and shown as such, and left five points to this PRD.

## Goals

- [ ] A member can propose a blocked number or a block rule to the shared list from the app.
- [ ] Every reveal leaves a record; a reveal that cannot be recorded does not happen.

## Non-goals

- Proposing an allow rule (shared lists are block-only, ADR-001, PRD-28; the server already refuses it).
- A proposal form with free text, a reason field, or proposal status shown back to the member.
- A typed reason on reveal, bulk reveal, member-side reveal (ADR-010, ADR-011 alternatives).
- A page listing all reveals, an export.
- The admin dialog and row mark (issue #82), the moderation page (issue #80).

## Breakdown and why it differs from the hand-off

| Issue | Scope | What the code says |
| ----- | ----- | ------------------ |
| [#72](https://github.com/chatondearu/nomorecallcenter/issues/72) | Server record of a reveal, feed field | Nothing exists. No UI dependency, so it starts with the epic and unblocks #82 (events page) and #74 (the landing states "chaque révélation est consignée"). |
| [#78](https://github.com/chatondearu/nomorecallcenter/issues/78) | Android action in the journal sheet and the rule row menu | The API exists and is block-only (`proposals/index.post.ts:52`). `ApiClient.propose` and `SyncCoordinator.proposeToGlobal` exist and no screen calls them. The work is Android only and needs the sheet of #75 and the menu of #76, so it comes last in the Android chain. |

## Decisions settled here (ADR-011 § Consequences)

**Confirmed by the maintainer on 2026-12-22** ("as recommended, no objection", relayed by the orchestrator). #72 implements them as written and amends ADR-011 with them.

| # | Question left by ADR-011 | Answer |
| - | ------------------------ | ------ |
| 1 | Where is the record stored | A table `number_reveals`: id, admin user id, event id, member user id, prefix, revealed at. The clear number is never copied into it. Event id is kept without a foreign key so the record survives the purge of the event. |
| 2 | What happens when it cannot be written | Fail closed. The insert and the read run in one transaction; on failure the endpoint answers an error and no number. |
| 3 | How long it is kept | 12 months, then purged lazily, the way events are (`events-retention.ts`). Longer than the event retention (90 days by default) on purpose: the trace outlives the data it protects. |
| 4 | Who can read it | Instance admins only. The events feed gives, per event, the latest reveal: when and by which admin (e-mail). No other reader, no member endpoint. |
| 5 | Is the member told | No, not in this version. The landing's privacy section states that an admin can reveal one number and that each reveal is recorded. |

## Users & scenarios

| Persona | Scenario |
| ------- | -------- |
| Member | A call-centre number was blocked by a personal rule. From the journal entry they tap "Proposer à la liste partagée"; a snackbar confirms. |
| Member | In Règles, they open the menu of a block rule and propose it. An allow rule has no such item. |
| Member without an instance | The action is disabled and says to connect an instance. |
| Instance admin | Reveals one number; the server records it. Later another admin sees that the event was revealed, by whom and when. |
| Instance operator | Asked "who looked at this number", they read the record for 12 months. |

## Requirements

### Functional — recorded reveal (#72)

- [ ] Schema `number_reveals` in `@nmcc/db` with one Drizzle migration; indexes on event id and on revealed at.
- [ ] `POST /api/admin/events/:id/reveal`: same contract as today (`{ number }`), plus the record. 400 / 403 / 404 paths write nothing.
- [ ] `GET /api/admin/events/feed`: each event gains `reveal: { at, by } | null` (latest).
- [ ] Purge of records older than 12 months, called where events are purged.
- [ ] `doc/api.md` and an amendment to ADR-011 state the five answers.

### Functional — propose (#78)

- [ ] Journal entry sheet: "Proposer à la liste partagée" for a blocked call only. It sends the exact number (`pattern`, `matchType: exact`).
- [ ] Rule row menu: the same item for a block rule only. It sends `personalRuleId`.
- [ ] No session: item disabled with "Connectez une instance pour proposer".
- [ ] Result as a snackbar naming the number or pattern: "+33 4 65 71 00 23 proposé à la liste partagée". Failure in French, server text not shown.

### Non-functional

- [ ] The record holds no clear number and no hash; prefix only (ADR-010 privacy line).
- [ ] No new permission, no new background work on Android.

## Related project memory

- ADRs: [[../decisions/ADR-011-admin-reveal-is-recorded|ADR-011]], [[../decisions/ADR-010-caller-number-storage|ADR-010]], [[../decisions/ADR-001-mvp-product-constraints|ADR-001]], [[../decisions/ADR-007-block-ttl-model|ADR-007]], [[../decisions/ADR-005-auth-model|ADR-005]]
- Audit: [`REPORT.md`](../design-audit/REPORT.md) part 4 decisions 3 and 5, ADM-06, AND-04
- Prototypes: [`android/03-journal.html`](../../design/prototypes/android/03-journal.html), [`android/04-rules.html`](../../design/prototypes/android/04-rules.html), [`admin/05-events.html`](../../design/prototypes/admin/05-events.html)
- Related: [[PRD-75-android-screens|PRD-75]], [[PRD-79-admin-console|PRD-79]], [[PRD-28-android-allow-and-screening-modes|PRD-28]]

## Open questions

1. Closed: the five reveal answers were confirmed on 2026-12-22.
2. Duplicate proposals: the server inserts one row per proposal, so two members proposing the same pattern give two rows. Issue #80 shows that as evidence ("proposé par N membres"). Whether one member may propose the same pattern twice is left as it is today (allowed); say so if it should be refused.

## Success metrics

- After a reveal, `number_reveals` has one more row and the feed shows it.
- With the insert made to fail, the endpoint returns no number.
- A proposal sent from the phone appears in `/proposals` of the admin.

## Implementation pointer

- [[../archive/plans/PLAN-72-recorded-reveal|PLAN-72]]
- [[../archive/plans/PLAN-78-android-propose-to-shared-list|PLAN-78]]
