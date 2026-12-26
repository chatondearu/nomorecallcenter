# PRD-172 — Allow numbers that a list blocks, and two contacts modes

- **Status**: implemented (#173–#177 merged), ships in 0.6.0; device check #178 still open
- **GitHub**: [#172](https://github.com/chatondearu/nomorecallcenter/issues/172)
- **Date**: 2026-12-26
- **Tags**: #product #android #privacy

Prototype and design note: `foam/prototypes/allowlist-contacts.html` and
`foam/prototypes/allowlist-contacts.md`, from
[PR #170](https://github.com/chatondearu/nomorecallcenter/pull/170) (merged before implementation).

## Problem

The block lists cover number ranges reserved for call centres. Some legitimate people and
professionals have numbers in those ranges. A member must be able to let one of them through
without opening the whole range. Allow rules and "Contacts uniquement" already exist
([[PRD-28-android-allow-and-screening-modes|PRD-28]]), but allowing takes a form, and with
contacts access granted a contact in a listed range is blocked.

## Goals

- [x] One tap on a journal call adds a **permanent** exact allow, with undo and removal
- [x] Allowed numbers have their own tab on the rules screen
- [x] Contacts are whitelisted **by default**; "Contacts only" stays as the second mode
- [x] A personal block beats a contact
- [x] GitHub APK: contacts' SMS pass the SMS filter

## Non-goals

- API or database change (an allow is a personal rule with `effect = allow`)
- A mode where lists apply to contacts
- Allow from the blocked-call notification
- Blocking SMS from non-contacts in "Contacts only"
- New Android permission or onboarding prompt

## Users & scenarios

| Persona | Scenario |
| ------- | -------- |
| Member | A doctor's secretary in a listed range was rejected. One tap in the journal, the next call rings |
| Member with contacts access | A friend whose number is in a listed range rings |
| Member | Blocks one contact personally: it no longer rings |
| GitHub APK user | A contact's SMS from a listed range arrives |

## Requirements

### Screening order (replaces PRD-28's)

First matching row wins.

| # | Call | Contacts always ring (default) | Contacts only |
| --- | --- | --- | --- |
| 1 | Hidden number | Blocked if "Bloquer les numéros masqués", else rings | Blocked |
| 2 | User allow (even if also user block, listed, or not a contact) | Rings | Rings |
| 3 | User block (contact or not) | Blocked ¹ | Blocked ¹ |
| 4 | Contact (even if listed) | Rings | Rings |
| 5 | Not a contact | Go on | Blocked |
| 6 | Listed | Blocked | (already blocked) |
| 7 | Anything else | Rings | (already blocked) |

¹ For a contact, only with contacts access: without it Android does not pass contacts' calls
to the app.

"Contact" is a number in the phone's contacts. "List" is the bundled ARCEP list or the
instance's shared list.

### Functional

- [ ] Journal sheet: "Autoriser ce numéro" acts at once (exact, permanent) with "Annuler"; then
      "Retirer des numéros autorisés". Nothing for a hidden number
- [ ] Rules tabs: **Bloqués · Autorisés · Liste partagée**; on "Autorisés" the button is
      "Autoriser un numéro" (allow, exact, permanent)
- [ ] Settings "Contacts" section: two radio choices replace the switch
- [ ] With contacts access, the contact is looked up in both modes
- [ ] Without access, "Contacts only" stays inactive and Settings warns; choosing it keeps the
      disclosure, then the system prompt; refusal stays on the default
- [ ] Stored `contacts_only`: `true` → Contacts only, `false` or unset → default. No migration screen
- [ ] SMS (`github`): user allow, then user block, then contact, then lists

### Non-functional

- [ ] The contact list never leaves the phone
- [ ] UI changes pass the parity gate ([[../decisions/ADR-013-ui-parity-gate|ADR-013]])

## Play policy and privacy

Contacts are now read in new places. They must be said before or when the code ships.

| Where contacts are read | Today | After |
| --- | --- | --- |
| Call screening | "Contacts only" | Both modes |
| "Tester un numéro" | "Contacts only" | Both modes |
| SMS filter (`github`) | Never | SMS sender looked up |

- In-app contacts disclosure: today it says the app lets only contacts through. It must say
  contacts always get through, and (`github`) that SMS senders are compared too.
- Privacy page (`/privacy`, FR and EN) and the public site: same two points. The page's own
  rule on announcing changes applies.
- With a consented instance, contacts' **calls** are already reported when access is granted.
  Contacts' SMS now pass, so fewer SMS are reported as blocked.
- A permanent allow designates a person or business the member trusts and is **sent in clear**
  as a rule pattern ([[../decisions/ADR-010-caller-number-storage|ADR-010]]).
- Play ([[../decisions/ADR-017-google-play-distribution|ADR-017]]): no new permission; contacts
  stay on the device, so the Data safety answers do not change. Check them again in
  [#148](https://github.com/chatondearu/nomorecallcenter/issues/148). The Contacts policy
  declaration is needed when targeting API 37. SMS changes stay in `src/github`.

## Related project memory

- [[PRD-28-android-allow-and-screening-modes|PRD-28]] (screening order amended here)
- [[../decisions/ADR-007-block-ttl-model|ADR-007]] (amendment of 2026-12-26)
- [[../decisions/ADR-014-incoming-calls-and-keyed-hash|ADR-014]],
  [[PRD-143-google-play-release|PRD-143]]

## Open questions

The design note's proposal is kept for each; none blocks the work.

1. No "lists apply to my contacts" mode: a personal block covers one contact.
2. Prefix allows stay as today, although a short prefix reopens a whole range.
3. "Contacts only" without contacts access (block every screened call) is not proposed; the
   platform behaviour is untested.
4. "Contacts only" does not block SMS from non-contacts (codes by SMS would be lost). Added
   here, not in the note.
5. Do hidden, unknown and payphone calls reach call screening at all? "Bloquer les numéros
   masqués" may never fire. Device check:
   [#178](https://github.com/chatondearu/nomorecallcenter/issues/178).

## Success metrics

- Each row of the table holds in a matcher test.
- A number allowed from the journal rings on its next call.

## Implementation pointer

[[../plans/PLAN-172-allow-and-contacts-modes|PLAN-172]]
