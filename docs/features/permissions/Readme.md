# Permissions

Permission management UI for the RBAC hierarchy (**screens → modules → privileges → permissions →
endpoints**). A permission is a named, assignable capability (`EMPLOYEE_VIEW`) composed of one or
more **module + privilege** mappings, each optionally bound to a list of API endpoints.

## Responsibilities

- List permissions with their status and module/privilege mappings.
- Search by permission/module/privilege and filter by status.
- Create a permission with at least one mapping; edit name/code/status and mappings.
- Delete a permission (hard delete on the backend).
- Small setup helpers so the page works before the rest of the RBAC data exists:
  - create a privilege inline when none exist,
  - link a privilege to the selected module when that module has no privileges yet.

## Key Components

- **PermissionsComponent** — `/permissions` page: registry, summary counters, form and delete flow
  (`frontend/src/app/pages/permissions.component.ts`).
- **PermissionService** — typed client for `/api/v1/permissions`
  (`frontend/src/app/core/services/permission.service.ts`).
- **ModuleService / PrivilegeService / EndpointService** — supporting lists for the mapping editor
  (`frontend/src/app/core/services/`).
- **Status model** — shared `ACTIVE | INACTIVE | DISABLED | REMOVED` type
  (`frontend/src/app/core/models/status.model.ts`).

## API Surface

Backed by `com.sagar.hr.permission.controller.PermissionController` (`/api/v1/permissions`, authenticated):

- `GET /api/v1/permissions` — list with `modulePrivileges[]`.
- `POST /api/v1/permissions` — create `{ name, code, status?, modulePrivileges: [{ moduleId, privilegeId, endpoints? }] }`.
- `PUT /api/v1/permissions/{id}` — update; omitting `modulePrivileges` keeps the current mappings.
- `DELETE /api/v1/permissions/{id}` — hard delete the permission and its mappings (returns 200).

Supporting calls: `GET /api/v1/modules` (module + its privileges), `GET /api/v1/privileges`,
`GET /api/v1/endpoints`, `POST /api/v1/privileges`, `PUT /api/v1/modules/{id}` (link privileges).

## Dependencies

- `screens`, `modules`, `privileges`, `endpoint` backend features.
- Shared UI kit (card, badge, button, input) and the dashboard shell.
- `authInterceptor` for the bearer token; `authGuard` on the route.

## Domain Rules

- `name` and `code` are unique — duplicates return `409`.
- A permission must have at least one mapping; an explicit empty list is rejected on update.
- The privilege must already be mapped to the module (`modules_privileges_mapping`), otherwise the
  API returns `400 Module '<name>' does not support privilege '<name>'` — the UI offers an inline
  “link privilege” action for this case.
- Duplicate `(moduleId, privilegeId)` pairs in one request return `409`.
- `endpoints` is a comma-separated `METHOD:PATH` list; entries are upserted into `endpoints` and
  linked to the module+privilege pair. The UI normalises method casing and validates tokens before
  submitting.
- Delete is permanent. Roles referencing the permission must be updated first (an FK block currently
  surfaces as a server error).

## Where It Lives

- **Frontend**: `frontend/src/app/pages/permissions.component.ts`, `frontend/src/app/core/services/{permission,module,privilege,endpoint}.service.ts`
- **Backend**: `backend/src/main/java/com/sagar/hr/permission/`
