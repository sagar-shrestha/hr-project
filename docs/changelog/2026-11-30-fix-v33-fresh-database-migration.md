# 2026-11-30 — Fix V33 so fresh databases can migrate

## What was done

- `V33__Merge_Employees_Into_Users.sql` now adds `employees.nid_number` defensively (`ALTER TABLE ... ADD COLUMN IF NOT EXISTS`) before the data merge. The column was never created by an earlier migration, so V33 failed with `column e.nid_number does not exist` on every database that had not applied it.
- Verified a database at v32 upgrades to v35 on startup (`V33`, `V34`, `V35` all `success = true`).
- Verified a completely empty database (`auth_db_scratch`) migrates V1 → V35 without manual steps.
- Re-ran the endpoint smoke checks against the fixed backend (login `200`, create `201`, same path + different method `201`, duplicate `409`, invalid method `400`, update without `status` `200`, delete `200`, deleted `404`).

## Files touched

- `backend/src/main/resources/db/migration/V33__Merge_Employees_Into_Users.sql` — added `employees.nid_number` before the merge `UPDATE`
- `docs/decisions/0003-edit-broken-v33-migration.md` — why an applied migration was edited
- `docs/database/Readme.md` — note on the V33 correction
- `docs/changelog/2026-11-29-endpoint-save-update-delete-hardening.md` — pre-existing issue marked as fixed

## Rationale

Flyway cannot skip a failed version, so the only way to unblock from-scratch installs was to repair V33 itself. The correction is additive and idempotent; the target schema after V35 is identical.

## Required follow-up for existing databases

Any database that already applied the old V33 now reports a checksum mismatch. Run once:

```bash
flyway repair
```

or, for a disposable local volume, re-create it (`docker compose down -v` then `docker compose up -d postgres_db redis`). The local `auth_db` Docker volume from before this change needs either treatment; `hr-postgres` was at v32 and migrated cleanly without repair.
