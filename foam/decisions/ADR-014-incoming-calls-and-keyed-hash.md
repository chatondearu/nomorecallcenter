# ADR-014 — Incoming calls only, keyed number hash

- **Status**: accepted
- **Date**: 2026-12-23
- **Tags**: #privacy #data #android

## Context

The Android app also reported dialled numbers ([#107](https://github.com/chatondearu/nomorecallcenter/issues/107)).
The display hash of [[ADR-010-caller-number-storage|ADR-010]] was an unsalted SHA-256: with the
8-digit prefix, a French number was found by about a thousand tries
([#108](https://github.com/chatondearu/nomorecallcenter/issues/108)).

## Decision

1. An instance receives **incoming calls and blocked SMS senders** only. Outgoing calls are
   not matched, journaled, queued or counted.
2. The display hash is `HMAC-SHA-256(NUMBER_HASH_SECRET, SHA-256 hex of the normalized digits)`,
   computed by the server. This replaces ADR-010 § 2. Keying the SHA-256 lets the migration
   rewrite stored hashes without reading clear numbers, including hash-only rows.
3. The secret has no default. Without it the API refuses events.

## Consequences

- Events stored before this change carry no direction: dialled numbers among them cannot be
  identified. Retention deletes them. The updated app drops its unsent queue.
- Changing the secret splits the grouping by number between old and new events.
- **Limit**: members and admins see hashes and can post events with any number, so they can
  still compare guesses against a hash. The key stops offline guessing only. Closing this
  means not returning hashes to them, which is not decided.
- Admins still see numbers through the recorded reveal
  ([[ADR-011-admin-reveal-is-recorded|ADR-011]]); whoever holds the database reads them in clear.

## Alternatives considered

| Alternative | Why rejected |
| ----------- | ------------ |
| Salt readable by clients | Same guessing as without it |
| Shorter prefix | Not enough alone; pattern counts less exact |
| Keep reporting outgoing calls | No product need; data minimisation |
