# 2026-12-03 — Permissions management frontend

## What was done

- Replaced the outdated `/permissions` page (name-only CRUD) with a permission manager that matches the
  current `PermissionController` contract: `name`, `code`, `status` and one or more
  `modulePrivileges[]` mappings (`moduleId`, `privilegeId`, `endpoints`).
- Added typed API clients: `permission.service.ts` (list/create/update/delete), `module.service.ts`
  (list + link privileges), `privilege.service.ts` (list/create) and `endpoint.service.ts` (list).
  All unwrap the `GlobalApiResponse.data` envelope — the previous permission service returned the
  envelope itself, so the old page never rendered real data.
- Extracted the shared `Status` type into `core/models/status.model.ts` and re-exported it from
  `screen.service.ts` so existing imports keep working.
- Mapping editor: module select → privilege select filtered to the module's privileges → optional
  endpoints input with suggestions from `GET /endpoints`. Client-side validation covers the
  at-least-one rule, duplicate pairs, missing module/privilege, and `METHOD:PATH` syntax.
- Setup helpers for an empty database: create a privilege inline and link it to the selected module
  (`PUT /modules/{id}` with the existing `privilegeIds` plus the new one).
- On edit, `modulePrivileges` is only submitted when the mappings actually changed; `status` is
  always sent.
- Added max-length guards on the inline privilege form (name 100, code 20) and the endpoints field
  (1000) so the UI cannot trigger a database length error.

## Files touched

- `frontend/src/app/pages/permissions.component.ts` — rewritten
- `frontend/src/app/core/services/permission.service.ts` — rewritten
- `frontend/src/app/core/services/module.service.ts` — new
- `frontend/src/app/core/services/privilege.service.ts` — new
- `frontend/src/app/core/services/endpoint.service.ts` — new
- `frontend/src/app/core/models/status.model.ts` — new
- `frontend/src/app/core/services/screen.service.ts` — re-exports the shared `Status`
- `docs/features/permissions/Readme.md` — new feature doc

## Verification

- `npm run build` succeeds.
- Headless Chrome E2E against the live backend:
  1. save a privilege from the inline panel,
  2. link it to the "View User" module,
  3. create a permission with that mapping and `GET:/api/v1/employees`,
  4. rename it,
  5. delete it — all with no console or page errors.
- Test rows (privilege, module-privilege pair, endpoint, permission) were removed from the database
  afterwards; the two seeded permissions remain untouched.

## Notes

- `DELETE /permissions/{id}` is a hard delete. If a role still references the permission, the
  `role_permissions` FK blocks it; the backend has no handler for `DataIntegrityViolationException`,
  so that surfaces as a 500 rather than a 409. Worth a follow-up.
- Permissions still require a pre-existing module+privilege pair. The page can create the privilege
  and link it, but modules themselves are still created from the Screens page (the current backend
  creates modules inline with a screen).
