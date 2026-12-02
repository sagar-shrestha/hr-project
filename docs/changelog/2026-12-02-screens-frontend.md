# 2026-12-02 — Screens management frontend

## What was done

- Added a `/screens` admin page that mirrors the backend `ScreensController` CRUD API:
  list, search, status filter, create, edit and delete screens.
- The create/edit form manages the screen's modules inline (name, code, status), because the
  backend requires at least one module on create and accepts `modules[]` on update.
- On edit, `modules` is only sent when the module list actually changed; otherwise the request omits
  it so the backend leaves the existing module links untouched.
- `status` is always sent on update — the backend writes it directly into a NOT NULL column.
- Added a "Screens" sidebar entry (visible to `ROLE_MODERATOR` and above) and the guarded `/screens` route.
- `ButtonComponent` now supports a `type` input (`submit` by default, so existing forms are unaffected);
  this lets "Add Module" and "Cancel" render as `type="button"` and stop submitting the form.
- Fixed the backend link between a screen and its modules: `ScreensMapper` now returns a mutable
  module list and `ScreensServiceImpl` sets the owning side (`Modules.screens`) before saving.
  Previously `POST /screens` stored modules with `screens_id = NULL`, so a freshly created screen
  came back from `GET /screens` with `modules: []`.

## Files touched

- `frontend/src/app/core/services/screen.service.ts` — new typed client for `/api/v1/screens`
- `frontend/src/app/pages/screens.component.ts` — new screen registry + form page
- `frontend/src/app/app.routes.ts` — `/screens` route behind `authGuard`
- `frontend/src/app/shared/components/dashboard-sidebar.component.ts` — "Screens" navigation item
- `frontend/src/app/shared/components/button.component.ts` — `type` input forwarded to the native button
- `backend/src/main/java/com/sagar/hr/screens/mapper/ScreensMapper.java` — mutable module list
- `backend/src/main/java/com/sagar/hr/screens/service/ScreensServiceImpl.java` — set `Modules.screens` on create/replace

## Verification

- Frontend production build succeeds.
- Backend suite: 65 tests green (`mvn test`), including the 12 screens tests.
- Live API against Postgres: `POST /screens` now returns linked modules (`screensId` set) and
  `GET /screens` lists them; `PUT` without `modules` keeps them, `PUT` with `modules` replaces them.
- Headless Chrome E2E: login → `/screens` → create screen with module → module chip visible →
  rename → delete, with no console or page errors.

## Rationale

The backend already exposed the full screens/modules hierarchy but had no UI to maintain it, so
screens could only be created through Postman. This page turns the API into a usable admin flow and
keeps the module-first validation rules (minimum one module, unique name/code) visible to the user.

## Notes

- `docs/api/Readme.md` describes a `moduleIds` contract for screens, but the current backend code
  accepts inline `modules[]`; the frontend matches the code in this repository.
- Backend update replaces a screen's modules (`clear()` + re-add) and its entity still has
  `orphanRemoval = true`; changing modules on a screen whose modules carry privilege mappings can
  conflict at the database level. Worth revisiting when the screens API is reworked.
