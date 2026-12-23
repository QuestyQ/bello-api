# Roadmap

bello-api moves forward one small, finished step a day. Each week has a spec in [`docs/specs/`](specs/), its tasks are issues under a milestone, and its design decisions go in [`docs/decisions/`](decisions/).

## How a day works

1. Take the top open issue in the current milestone. Busy day? Take one labelled `small`.
2. Branch from `main`, named after the issue: `git switch -c 6-validation-rules`.
3. Do the work with its test. Commit and push.
4. Open a pull request with `Closes #6`. Merge it the same day once CI is green.

Every commit leaves the build green and does one real thing. A skipped day is fine. A filler commit isn't.

## End of a week

Tick the week in the README, tag a release (`v0.N.0`), write the next week's spec and open its issues.

## Weeks

| Week | Goal | Status |
|---|---|---|
| 1 | Shift API with validation, error handling and JWT auth ([spec](specs/week-1-shift-api.md)) | In progress: [milestone](https://github.com/QuestyQ/bello-api/milestone/1) |
| 2 | Offline sync: idempotency keys and optimistic locking | Spec to write |
| 3 | Scheduling engine: free windows, collisions, timezone/DST safety | Spec to write |
| 4 | Shift-change events: transactional outbox, RabbitMQ, dead-letter queue | Spec to write |
| 5 | Calendar feed: Redis caching, ETags, rate limiting | Spec to write |
| 6 | Resilient external calendar import | Spec to write |
| 7 | OpenAPI contract, web client integration, observability, deployment | Spec to write |
| 8 | Analytics pipeline and load testing | Spec to write |
