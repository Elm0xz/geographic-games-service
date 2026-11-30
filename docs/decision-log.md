# Decision log

Decisions and assumptions that are not evident from a single place in the code. Newest entries go at the top.

## 2. Weekly ranking request assumes that all entries of the week were sent (GEOG-15)

**Context:** The first request for a weekly ranking calculates and persists it, which closes the week for new entries of
the game (`WEEK_CLOSED`). The service can't tell whether more entries of that week are still to come.

**Decision:** The client is responsible for sending all entries of the week before requesting its ranking. The service
only checks that the week is already allowed to be closed.

**Consequences:** Entries sent after the ranking was calculated are rejected. A game without any results in the week has
no ranking persisted, so its week stays open.

## 1. Entries are accepted after the daily ranking of their date becomes available (GEOG-15)

**Context:** A daily ranking becomes available once the configured offset has passed since the end of the day. Some
entries of that day may be delivered later. The same client submits entries and publishes rankings.

**Decision:** Daily ranking availability doesn't limit entry submission. Entries are accepted until their week is closed,
which also allows archival results to be backfilled.

**Consequences:** Daily rankings are calculated on demand, so a later entry changes the ranking returned for its date.
The client decides when to publish it.
