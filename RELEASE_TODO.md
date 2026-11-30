# Release to-do

## 1. Archival data backfill

Done on the production database before the server is made available. Order matters.

- [ ] Create the games and players with their production data (including `resetTimezone` of each game)
- [ ] Transform the spreadsheet results (already calculated, no timestamps) into JSON, with `submittedAt` set to the
      migration day, and send them to `POST /api/daily-entries`
- [ ] Send the results from the chat archives, with their original timestamps, to `POST /api/daily-entries`
- [ ] Review `failures` in the responses: a batch with rejected entries still returns 200
- [ ] Close the archival weeks: call `GET /api/weekly-ranking` for every one of them, only once all their entries are
      loaded. A closed week rejects new entries (`WEEK_CLOSED`); games without results in the week stay open
- [ ] Compare the calculated weekly rankings with the spreadsheet

## 2. After the backfill

- [ ] Reject entries with dates earlier than the first game result (around 2025-12, exact date to be established),
      re-using the currently unused `AddDailyEntryFailure.Reason.INVALID_DATE`

## 3. To be confirmed

- [ ] Production authentication: users are defined only in the `local` profile (`LocalUsersConfig`), and `SecurityConfig`
      has a TODO to replace HTTP Basic with OAuth2. Needed before the backfill, as it goes through the API
- [ ] Production deployment must not use the `local` profile: it truncates the database and creates test users
