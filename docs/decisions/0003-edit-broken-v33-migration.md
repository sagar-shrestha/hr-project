# 0003 — Edit the broken V33 migration instead of working around it

**Status**: Accepted

**Date**: 2026-11-30

## Context

`V33__Merge_Employees_Into_Users.sql` copies employee profile data into `users` in step 5, including:

```sql
nid_number = e.nid_number,
```

No migration ever created `employees.nid_number`:

- `employees` is created in `V7__Add_Department_Id_To_Employees.sql` without that column;
- `employees_AUD` in `V16__Create_Envers_Audit_Tables.sql` has no `nid_number` either;
- `nid_number` appears only in V33 (for `users` and `users_AUD`).

As a result, any database that had not yet applied V33 failed at that migration with:

```
ERROR: column e.nid_number does not exist
```

and the application could not start. This included every from-scratch install, so new environments and teammates were blocked, not just the original author's machine.

The project rule says existing migrations must never be modified. That rule protects databases which already applied the migration (Flyway checksums). Here the migration itself was defective, so no amount of new migrations could repair it: Flyway cannot skip a failed version, and a later migration (V36+) runs after V33.

## Decision

Correct V33 in place by adding the column defensively before the merge:

```sql
-- 4b. employees.nid_number was never created by an earlier migration; add it
-- defensively so this merge also works on a database migrated from scratch.
-- The column is dropped together with the table in step 10.
ALTER TABLE employees ADD COLUMN IF NOT EXISTS nid_number VARCHAR(50);
```

The target schema is unchanged: `users.nid_number`, its partial unique index, and `users_AUD.nid_number` stay as they were, and `employees` is dropped at the end of the same migration.

## Consequences

- Positive: from-scratch migrations now run V1 → V35 on an empty database; verified against a fresh `auth_db_scratch` database.
- Positive: no manual bootstrap step is required for new environments.
- Negative: V33's checksum changed, so any database that had already applied V33 must be repaired once with `flyway repair` (or by re-creating a disposable dev volume). Databases below V33 are unaffected, and databases above V33 only need the repair.
- Note: this is a one-time exception. Future schema fixes must go through a new migration.
- Follow-up (not done here): a Testcontainers test that runs Flyway against an empty Postgres would catch this class of bug automatically.

## Alternatives considered

- **Flyway callback (`beforeEachMigrate.sql`)**: leaves the broken migration in place and hides schema mutation outside the migration history. Conforms to the "never edit" rule but keeps a trap for readers.
- **Documented manual bootstrap** (`migrate -target=32`, `ALTER TABLE`, `migrate`): every new developer and every CI run would need the step; not enforceable.
- **Squash history into a new baseline**: cleanest long-term, but requires baselining every existing database and losing V1–V35 history.
