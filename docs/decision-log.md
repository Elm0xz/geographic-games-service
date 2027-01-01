# Decision log

Decisions and assumptions that are not evident from a single place in the code. Newest entries go at the top.

## 4. Roles list their permissions explicitly and are named by capability (GEOG-31)

**Context:** Roles used to form a hierarchy in which each role inherited everything below it, so a user who only submits
results could also read reports. Reporting and the rest of the API serve different purposes and need separate access.

**Decision:** Endpoint rules check permissions (`REPORTS`, `RANKINGS`, `SETUP`), and each role (`REPORTING`, `RANKING`,
`ADMIN`) lists its permissions explicitly, without inheritance. Roles are named after what they allow, not after the
client using them: the service doesn't know who its clients are, and assigning roles to them is a matter of deployment
configuration.

**Consequences:** No role gets access implicitly: a new permission has to be added to every role that needs it,
including `ADMIN`. Reporting can't use endpoints outside `/api/reports/**`, so the lists of games and players are
available there separately. `GET /api/games` returns only active games, while the report lists all of them with their
state.

## 3. A game can be deactivated only when all its weeks with entries are ranked (GEOG-18)

**Context:** An inactive game accepts no new entries and is left out of the weekly ranking calculation. A week of an
inactive game that has entries but no persisted weekly ranking could therefore never be ranked.

**Decision:** Deactivation is refused (409) while the game has daily entries in any week without a persisted weekly
ranking. Deactivation can't be undone. The check and the update aren't atomic with entry submission: an entry batch
saved at the same moment as a manual deactivation may pass the inactive check. The risk is accepted because
deactivation is a rare manual admin action; automated deactivation (GEOG-42) would remove the timing issue.

**Consequences:** Before deactivating a game, the admin has to request the weekly ranking of every week in which the
game was played, including the current one once it can be closed. Every week of an inactive game with entries thus
has its ranking, which stays visible in reporting.

## 2. Weekly ranking request assumes that all entries of the week were sent (GEOG-10)

**Context:** A weekly ranking may be requested only once its week is over and the configured offset has passed since its
end. The service can't tell whether more entries of that week are still to come. The first weekly ranking request
calculates and persists the ranking, which closes the week for new entries of the game (`WEEK_CLOSED`).

**Decision:** Clients are responsible for sending all entries of the week before its ranking is requested. The service
only checks that the week is already allowed to be closed.

**Consequences:** Entries sent after the ranking was calculated are rejected. A game without any results in the week has
no ranking persisted, so its week stays open.

## 1. Entries are still accepted after the daily ranking of their date becomes available (GEOG-9)

**Context:** A daily ranking becomes available once the configured offset has passed since the end of the day. Some
entries of that day may be delivered later.

**Decision:** Daily ranking availability doesn't limit entry submission. Entries are accepted until their week is
closed, which also allows older results to be backfilled.

**Consequences:** Daily rankings are calculated on demand, so repeated requests for the same date may return different
rankings until its week is closed. After that, no further changes are allowed.
