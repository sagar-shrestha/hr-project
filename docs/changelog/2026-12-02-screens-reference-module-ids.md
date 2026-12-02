# 2026-12-02 — Screens save by module id

## What was done

- `POST /api/v1/screens` and `PUT /api/v1/screens/{id}` now take `moduleIds: [Long]` instead of a `modules[]` object array. Modules are created through `POST /api/v1/modules` and linked to a screen by id; a screen no longer creates modules inline.
- `moduleIds` is mandatory on create (`@NotEmpty`, null elements rejected) and optional on update (omitted = keep current links, `[]` = 400).
- Linking rules:
  - unknown id → `404 Module not found with id(s): [..]`
  - duplicate ids → `409 Duplicate module id in request`
  - module already linked to another screen → `409 Module '<name>' is already linked to screen <id>`
  - on update, modules removed from the list are unassigned (`screens_id = NULL`), not deleted
- `Screens.modules` is now a plain `@OneToMany(mappedBy = "screens")` — `cascade = ALL` and `orphanRemoval = true` were removed, so unassigning a module can never delete it.
- `ModuleRequest` DTO and `ScreensMapper.buildModules` deleted; `ScreensMapper` only maps screen fields now.
- Fixed a latent 500 on `PUT /api/v1/screens/{id}`: omitting `status` wrote `NULL` into `screens.status` (NOT NULL). It now keeps the existing status. The same defect was fixed in `PUT /api/v1/modules/{id}`.
- Added `/error` to the `permitAll` matchers in `SecurityConfig`. Previously, any server-side exception was re-dispatched to `/error`, denied as unauthenticated, and reported to clients as a misleading `401` instead of the real `500`/`400`.

## Files touched

- `backend/src/main/java/com/sagar/hr/screens/dto/request/CreateScreensRequest.java` — `moduleIds` with `@NotEmpty`
- `backend/src/main/java/com/sagar/hr/screens/dto/request/UpdateScreensRequest.java` — `moduleIds` with `@Size(min = 1)`
- `backend/src/main/java/com/sagar/hr/screens/service/ScreensServiceImpl.java` — resolve/link/unlink modules, status fallback
- `backend/src/main/java/com/sagar/hr/screens/mapper/ScreensMapper.java` — screen-only mapping
- `backend/src/main/java/com/sagar/hr/screens/entity/Screens.java` — inverse collection without cascade/orphan removal
- `backend/src/main/java/com/sagar/hr/screens/dto/request/ModuleRequest.java` — deleted
- `backend/src/main/java/com/sagar/hr/modules/service/ModulesServiceImpl.java` — status fallback on update
- `backend/src/main/java/com/sagar/hr/security/config/SecurityConfig.java` — `/error` permitAll
- `backend/src/test/java/com/sagar/hr/screens/controller/ScreensControllerTest.java` — rewritten for `moduleIds`
- `backend/src/test/java/com/sagar/hr/screens/service/ScreensServiceImplTest.java` — link/unlink/409/404/status cases

## Verification

- Unit tests: 17 screens tests (6 controller, 11 service) green; full suite 39 green.
- Live run against Postgres:
  - `POST /screens` without `moduleIds` → `400 moduleIds: at least one module id is required`
  - unknown id → `404 Module not found with id(s): [999999]`
  - two module ids → `201`, both modules get `screensId` of the new screen
  - second screen with an already-linked module → `409`
  - `PUT` with a single id and no `status` → `200`, status stayed `ACTIVE`, removed module's `screensId` became `null`

## Notes

- Existing rows created before this change are untouched: `User Controller` (screen) still has no modules, and `CREATE-USER` / `UPDATE-USER` / `User Controller` modules are unassigned. They can be linked by sending their ids in `moduleIds`.
- No Flyway migration needed — `modules.screens_id` already exists and is nullable.
