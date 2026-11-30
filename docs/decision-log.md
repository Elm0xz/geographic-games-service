# Decision log

Decisions and assumptions that are not evident from a single place in the code. Newest entries go at the top.

## 2. Weekly ranking request assumes that all entries of the week were sent (GEOG-10)

**Context:** A weekly ranking may be requested only once its week is over and the configured offset has passed since its
end. The service can't tell whether more entries of that week are still to come. The first weekly ranking request calculates 
and persists the ranking, which closes the week for new entries of the game
(`WEEK_CLOSED`). 

**Decision:** Clients are responsible for sending all entries of the week before its ranking is requested. The service
only checks that the week is already allowed to be closed.

**Consequences:** Entries sent after the ranking was calculated are rejected. A game without any results in the week has
no ranking persisted, so its week stays open.

## 1. Entries are still accepted after the daily ranking of their date becomes available (GEOG-9)

**Context:** A daily ranking becomes available once the configured offset has passed since the end of the day. Some
entries of that day may be delivered later.

**Decision:** Daily ranking availability doesn't limit entry submission. Entries are accepted until their week is closed,
which also allows older results to be backfilled.

**Consequences:** Daily rankings are calculated on demand, so repeated requests for the same date may return different
rankings until its week is closed. After that, no further changes are allowed.
