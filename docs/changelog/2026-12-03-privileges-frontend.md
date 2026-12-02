# 2026-12-03 — Privileges management frontend

## What was done

- Added the `/privileges` page (sidebar: Privileges, `ROLE_MODERATOR`+) for the existing
  `PrivilegesController` CRUD API: list, search, status filter, create, edit and deactivate.
- Extended `privilege.service.ts` from list/create to full CRUD (`getById`, `update`, `delete`).
  `update` always sends `status`, because the backend writes it straight into a NOT NULL column.
- The registry shows which modules already use each privilege (“Used by” chips, derived from
  `GET /api/v1/modules`) plus summary counters (total / active / module links).
- Deactivate is a soft delete; the confirmation explains the row becomes `INACTIVE`, and the list
  keeps showing it with an `INACTIVE` badge after the refresh.
- Added a `maxlength` input to the shared `InputComponent` (forwarded to the native input) and used it
  to cap the privilege code at 20 characters — the `privileges.code` column is `varchar(20)`, and
  longer values fail with a database error.

## Files touched

- `frontend/src/app/pages/privileges.component.ts` — new page
- `frontend/src/app/core/services/privilege.service.ts` — full CRUD + typed update request
- `frontend/src/app/shared/components/input.component.ts` — `maxlength` input
- `frontend/src/app/app.routes.ts` — `/privileges` route behind `authGuard`
- `frontend/src/app/shared/components/dashboard-sidebar.component.ts` — “Privileges” nav item
- `docs/features/privileges/Readme.md` — frontend section

## Verification

- `npm run build` succeeds.
- Headless Chrome E2E against the live backend: page renders → create privilege (ACTIVE, “Not linked
  to any module”) → rename → deactivate (row becomes INACTIVE) — no console or page errors.
- The test privilege was removed from the database afterwards; other data (permissions, the
  user-created privilege) was left untouched.

## Notes

- `DELETE /api/v1/privileges/{id}` returns `204` and only flips `status`/`active`; `findAll` includes
  inactive rows, so the page intentionally displays them.
- Linking a privilege to a module is done from the Permissions page (or `PUT /api/v1/modules/{id}`),
  not here; the Privileges page shows the resulting usage read-only.
