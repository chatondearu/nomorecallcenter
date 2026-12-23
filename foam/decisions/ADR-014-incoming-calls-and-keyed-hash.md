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
3. The secret has no default. Without it the API refuses events, and the admin proposals and
   shared-list routes answer `500` when they hold a full-number pattern.

4. No member-facing response carries the hash: ingest and both stats routes omit it. The
   admin feed keeps it. This replaces ADR-010 § 2 for members.

## Consequences

- Events stored before this change carry no direction: dialled numbers among them cannot be
  identified. Retention deletes them. The updated app drops its unsent queue.
- Changing the secret splits the grouping by number between old and new events.
- Members cannot compare guesses: they can post any number but read no hash. They still see
  other members' 8-digit prefixes, about a thousand French numbers each.
- **Limit**: an admin can post guessed numbers and compare them in the feed, which finds a
  number without the record of [[ADR-011-admin-reveal-is-recorded|ADR-011]]. An admin can also
  test a guess by proposing it as a pattern and reading `matchingCalls30d`. Whoever holds the
  database reads numbers in clear.

## Alternatives considered

| Alternative | Why rejected |
| ----------- | ------------ |
| Salt readable by clients | Same guessing as without it |
| Shorter prefix | Not enough alone; pattern counts less exact |
| Keep reporting outgoing calls | No product need; data minimisation |
