# Allow list and contacts: design note

- **Status**: draft, for the maintainer to decide
- **Prototype**: [`allowlist-contacts.html`](allowlist-contacts.html) (open it in a browser; French UI, fake numbers)
- **Tags**: #product #android #privacy

## Problem

The block lists cover number ranges reserved for call centres. Some legitimate people and
professionals have numbers in those ranges. A member must be able to let one of them through
without opening the whole range.

## Already in the code vs new

Most of the request exists since [[../prd/PRD-28-android-allow-and-screening-modes|PRD-28]].

| Request | Today | Proposed |
| --- | --- | --- |
| Allow a filtered number | Journal sheet "Autoriser ce numéro" opens the rule form (exact, **7 days**) | One tap: exact, **permanent**, snackbar with "Annuler"; the sheet then offers "Retirer" |
| Manage allowed numbers | Allow rules mixed with block rules in Règles › Personnelles; form defaults to block, prefix, 7 days | Tabs **Bloqués · Autorisés · Liste partagée**; on "Autorisés" the button is "Autoriser un numéro" (allow, exact, permanent) |
| Contacts always ring (lists filter the rest) | True **only while contacts access was never granted** (see below). With access and "Contacts uniquement" off, a contact in a listed range is blocked | Default mode, with or without access |
| Contacts only | Switch "Contacts uniquement"; a contact in a listed range **is blocked** | Second mode; a contact is no longer blocked by a list |
| Matching, TTL, sync | `decideScreen`, personal rules with `effect`, `/api/rules` | Unchanged, except the order below |

## Platform fact

Android passes a call from a contact to a `CallScreeningService` only if the app holds
`READ_CONTACTS`
([reference](https://developer.android.com/reference/android/telecom/CallScreeningService),
read 2026-12-26 through a summarising fetch: wording not verbatim, not tested on a device).
The app has `minSdk` 29. Consequences:

- The default mode needs **no new permission and no new prompt** (nothing changes in onboarding).
- When access is granted, the app must look the contact up in **both** modes (today only in
  "Contacts uniquement").
- Without access, a personal block on a contact's number has no effect, and contacts' calls are
  neither journaled nor reported.

## Screens

| Screen | Change |
| --- | --- |
| Historique, call sheet | "Autoriser ce numéro" acts at once. "Retirer des numéros autorisés" once allowed. Nothing to allow for a hidden number. Other actions (block, propose, copy) unchanged, left out of the prototype |
| Règles | Third tab. Allow rows keep the switch, the row menu (Prolonger, Rendre permanente, Supprimer) and undo |
| Rule form | Same form; defaults follow the tab. Validation as today (`exactNumberError`, duplicate) |
| Paramètres | New "Contacts" section with two radio choices, replacing the switch |
| Accueil | Card line says that contacts ring, or "Contacts uniquement" as today |
| Tester un numéro | Follows the new order. The "in my contacts" checkbox is a prototype control only |

The shared-list switches stay: they open a whole range on this phone, the allow list opens one number.

## Precedence

First matching row wins. "Contact" means a number in the phone's contacts. "List" means the
bundled ARCEP list or the instance's shared list.

| # | Call | Contacts always ring (default) | Contacts only |
| --- | --- | --- | --- |
| 1 | Hidden number | Blocked if "Bloquer les numéros masqués", else rings | Blocked |
| 2 | User allow (even if also user block, listed, or not a contact) | Rings | Rings |
| 3 | User block (contact or not) | Blocked ¹ | Blocked ¹ |
| 4 | Contact (even if listed) | Rings | Rings |
| 5 | Not a contact | Go on | Blocked |
| 6 | Listed | Blocked | (already blocked) |
| 7 | Anything else | Rings | (already blocked) |

¹ For a contact, only when contacts access is granted (see "Platform fact").

Code delta in `decideScreen`: personal block moves before the contacts check, and a contact
returns "allow" before the list. `matchSource` and `decideIncoming` follow.

## Permission denied, revoked, existing users

- **Default mode, access refused or never asked**: nothing to do; Android lets contacts ring.
- **Choosing "Contacts only"**: current disclosure, then the system prompt. Refused: the choice
  stays on the default mode, snackbar with "Ouvrir les réglages" (as today).
- **Access revoked while "Contacts only" is chosen**: the mode is inactive (current rule: never
  block everyone because a permission is missing). Settings shows a warning with "Autoriser
  l'accès".
- **Existing users**: the stored `contacts_only` flag maps to the mode: `true` → Contacts only,
  `false` or unset → default. No prompt, no migration screen.
- **Behaviour changes for them**: (a) a contact in a listed range now rings, in both modes, for
  those who granted access; (b) nothing else.

## Server, sync, privacy

- No API or database change: an allow is a personal rule with `effect = allow`
  ([[../decisions/ADR-007-block-ttl-model|ADR-007]]).
- With an instance connected, an allowed number is **sent in clear** as a rule pattern. It now
  designates a person or business the member trusts, and permanent rules do not expire. The
  consent text already says rules are sent.
- The contact list still never leaves the phone. Contacts' calls are reported only when access is
  granted and an instance is connected
  ([[../decisions/ADR-014-incoming-calls-and-keyed-hash|ADR-014]],
  [[../decisions/ADR-010-caller-number-storage|ADR-010]]).
- Play: no new permission ([[../decisions/ADR-017-google-play-distribution|ADR-017]]). The contacts
  disclosure text changes slightly ("and the allowed numbers").
- If accepted, PRD-28's screening order needs an amendment.

## Out of the prototype

- SMS filter (`github` variant): it uses the lists and rules without the contacts check.
- Allow from the blocked-call notification.

## Open questions

1. **Duration of a one-tap allow**: permanent (proposed) or 7 days as the form does today?
2. **User block vs contact**: the block wins (proposed). Or should a contact always ring?
3. **A way to filter contacts too?** The two modes leave no "lists apply to my contacts" choice;
   a personal block covers one contact, only with access granted. Is that enough?
4. **SMS**: should the default mode also let contacts' SMS through (needs a contact lookup in the
   receiver)?
5. **Three tabs** (proposed) or keep "Personnelles" with a filter?
6. **Prefix allows** ("Début de numéro" with Autoriser): keep them? A short prefix reopens a whole range.
7. **Contacts only without access**: since contacts then ring anyway, the app could block every
   call it receives and need no permission. It depends on the platform behaving as documented;
   to test on real devices before relying on it. Not proposed.
8. Seen while reading, not part of this request: the same reference says hidden, unknown and
   payphone calls are not passed to the service, so "Bloquer les numéros masqués" may never fire.
   Check on a device?
