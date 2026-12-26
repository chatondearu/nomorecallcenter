# PLAN-172 — Allow numbers that a list blocks, and two contacts modes

- **Status**: draft
- **PRD**: [[../prd/PRD-172-allow-and-contacts-modes|PRD-172]]
- **GitHub**: [#172](https://github.com/chatondearu/nomorecallcenter/issues/172)
- **Date**: 2026-12-26

## Summary

New screening order (contacts ring by default, personal block first), then one-tap permanent
allow, a rules tab for allowed numbers and a two-choice contacts setting. Android, plus privacy
texts. Prototype: `foam/prototypes/allowlist-contacts.html`
([PR #170](https://github.com/chatondearu/nomorecallcenter/pull/170), merged before slice 1).

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../decisions/ADR-007-block-ttl-model\|ADR-007]] | Allows are personal rules; precedence in the 2026-12-26 amendment |
| [[../decisions/ADR-013-ui-parity-gate\|ADR-013]] | Changed screens: prototype, `design/parity.json`, `ScreenCaptureTest` |
| [[../decisions/ADR-014-incoming-calls-and-keyed-hash\|ADR-014]] | Incoming calls only |
| [[../decisions/ADR-017-google-play-distribution\|ADR-017]] | SMS code in `github` only; no new permission |

## Order

1 first. 3 and 4 are independent of it and of each other. 2 and 5 need 1. Slices 1, 2 and 5 all
touch contacts texts: merge them in order. The device check is independent.

| Slice | Issue | Content |
| ----- | ----- | ------- |
| 1 | [#173](https://github.com/chatondearu/nomorecallcenter/issues/173) | Screening order |
| 2 | [#174](https://github.com/chatondearu/nomorecallcenter/issues/174) | SMS from contacts |
| 3 | [#175](https://github.com/chatondearu/nomorecallcenter/issues/175) | One-tap allow |
| 4 | [#176](https://github.com/chatondearu/nomorecallcenter/issues/176) | Three tabs |
| 5 | [#177](https://github.com/chatondearu/nomorecallcenter/issues/177) | Contacts setting |
| Check | [#178](https://github.com/chatondearu/nomorecallcenter/issues/178) | Hidden numbers on a device |

## Slice 1 — Screening order (#173)

- [ ] Matcher: hidden → user allow → user block → contact → contacts-only → lists
- [ ] Contact looked up whenever access is granted, whatever the mode
- [ ] Journal source and number test follow the same order
- [ ] Contacts disclosure, `/privacy` (FR, EN) and site privacy text updated

## Slice 2 — SMS from contacts (#174)

- [ ] `github` SMS filter looks the sender up and uses the matcher's precedence, with
      contacts-only never applied to SMS
- [ ] Alphanumeric senders behave as today
- [ ] Disclosure (`github` wording only) and privacy page mention SMS senders

## Slice 3 — One-tap allow (#175)

- [ ] Sheet action adds a permanent exact allow; snackbar undo restores the previous state
- [ ] An existing temporary exact allow becomes permanent (no duplicate)
- [ ] "Retirer" removes the exact allow only; a number allowed by a prefix says so instead

## Slice 4 — Three tabs (#176)

- [ ] Bloqués · Autorisés · Liste partagée; form defaults follow the tab
- [ ] Parity prototype and captures

## Slice 5 — Contacts setting (#177)

- [ ] Two radio choices over the existing `contacts_only` flag (default: contacts always ring)
- [ ] Refusal and revoked-access states
- [ ] Home card and public site texts; parity captures

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Contacts-passing platform fact is wrong (read from the reference, untested) | Device check #178 before release |
| Lookup in both modes slows screening | One indexed query, only with access; stays within the screening budget |
| Privacy text lags behind the code | Text ships in the same PR as the read |

## Test plan

Seams: the pure matcher, `decideIncoming`, `matchSource`, the SMS decision, the Compose screens.

- [ ] Matcher: every row of the PRD table, both modes
- [ ] SMS decision: contact allowed, user block wins, no access unchanged
- [ ] One-tap allow, undo, remove
- [ ] Contacts flag mapping and revoked access

## Verification

- [ ] `pnpm run test`, `pnpm run typecheck`
- [ ] `cd android && ./gradlew :matcher:test :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest`
- [ ] `nix develop -c pnpm ui:parity` for slices with screens
