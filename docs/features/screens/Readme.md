# Screens

Screen management UI for the RBAC hierarchy: **screens → modules → privileges → permissions → endpoints**.
A screen represents a top-level application area (for example "User Management") and owns the
modules it exposes. The page lets an administrator create, rename, re-status and delete screens,
and maintain each screen's module list.

## Responsibilities

- List every screen with its code, status and linked modules.
- Search screens by name/code/module and filter by status.
- Create a screen together with its modules (the backend requires at least one module).
- Update a screen's name, code and status, and optionally replace its modules.
- Delete a screen (soft delete on the backend).

## Key Components

- **ScreensComponent** — `/screens` page: registry list, summary counters, create/edit form and
  delete confirmation (`frontend/src/app/pages/screens.component.ts`).
- **ScreenService** — typed HTTP client for `/api/v1/screens`
  (`frontend/src/app/core/services/screen.service.ts`).
- **DashboardSidebarComponent** — exposes the "Screens" navigation entry to `ROLE_MODERATOR` and above
  (`frontend/src/app/shared/components/dashboard-sidebar.component.ts`).

## API Surface

Backed by `com.sagar.hr.screens.controller.ScreensController` (`/api/v1/screens`, authenticated):

- `GET /api/v1/screens` — list screens with their modules.
- `GET /api/v1/screens/{id}` — single screen with modules.
- `POST /api/v1/screens` — create `{ name, code, status?, modules: [{ name, code, status? }] }`.
- `PUT /api/v1/screens/{id}` — update `{ name, code, status, modules? }`; omitting `modules`
  keeps the current module links.
- `DELETE /api/v1/screens/{id}` — soft delete.

## Dependencies

- Backend `screens` and `modules` packages (a module is persisted through the screen it belongs to).
- Shared UI kit: card, badge, button and input components.
- Auth token attached by `authInterceptor`; page is guarded by `authGuard`.

## Domain Rules

- A screen must always have at least one module; removing every module is rejected.
- Module `name` and `code` are globally unique, so the API returns `409` for duplicates.
- `status` is required on update (the backend writes it straight through); the form always sends it.
- `code` must be unique per screen and is stored uppercase in this UI.
- Editing the module list replaces the screen's modules (see the screens changelog).
- Modules are persisted by the screen that owns them (`Modules.screens`), so a created screen
  always returns its modules on the next read.

## Where It Lives

- **Frontend**: `frontend/src/app/pages/screens.component.ts`, `frontend/src/app/core/services/screen.service.ts`
- **Backend**: `backend/src/main/java/com/sagar/hr/screens/`
