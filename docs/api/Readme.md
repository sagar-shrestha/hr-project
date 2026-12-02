# API Reference

## Department Management

| Method | Path | Description | Auth |
|---|---|---|---|
| GET | /api/v1/departments | List all departments | Required |
| GET | /api/v1/departments/{id} | Get a department by id | Required |
| POST | /api/v1/departments | Create a department | Required |
| PUT | /api/v1/departments/{id} | Update a department | Required |
| DELETE | /api/v1/departments/{id} | Soft delete a department | MODERATOR+ |

## Leave Management

| Method | Path | Description | Auth |
|---|---|---|---|
| POST | /api/v1/leaves/apply | Apply for leave | Required |
| POST | /api/v1/leaves/{id}/approve | Approve a pending leave | MODERATOR+ |
| POST | /api/v1/leaves/{id}/reject | Reject a pending leave | MODERATOR+ |
| GET | /api/v1/leaves/my | List own leave requests | Required |
| GET | /api/v1/leaves/pending | List all pending leaves | MODERATOR+ |
| GET | /api/v1/leaves/balance | View own leave balance | Required |
| POST | /api/v1/leaves/initialize-balance | Initialize leave balances for the year | ADMIN+ |

## Permissions

Permissions carry a `status` (`ACTIVE`/`INACTIVE`/`DISABLED`/`REMOVED`) and one or more **module + privilege mappings**. `name` and `code` are unique — duplicates return `409`.

```json
POST /api/v1/permissions
{
  "name": "View Employee",
  "code": "EMPLOYEE_VIEW",
  "status": "ACTIVE",
  "modulePrivileges": [
    { "moduleId": 1, "privilegeId": 2, "endpoints": "GET:/api/v1/employees,POST:/api/v1/employees" }
  ]
}
```

- `modulePrivileges` is required on create (`400` when missing/empty); on `PUT` it is optional (`null` keeps the current mappings, `[]` is rejected).
- The pair must already exist in `modules_privileges_mapping` (module created with that `privilegeId`), otherwise `400 Module '<name>' does not support privilege '<name>'`; unknown ids return `404`, duplicate pairs in one request `409`.
- `endpoints` is a comma-separated `METHOD:PATH` list. Each entry is upserted into `endpoints` (reused when the path+method already exists) and linked to the module+privilege pair; invalid entries return `400`.
- Responses include `modulePrivileges[]` with module/privilege id, name, code and the `endpoints` text.

| Method | Path | Description | Auth |
|---|---|---|---|
| GET | /api/v1/permissions | List all permissions (status + module/privilege mappings) | Required |
| POST | /api/v1/permissions | Create a permission with module/privilege mappings | Required |
| PUT | /api/v1/permissions/{id} | Update a permission and optionally replace its mappings | Required |
| DELETE | /api/v1/permissions/{id} | Delete a permission and its mappings (returns 200 + GlobalApiResponse) | Required |

## Privileges

| Method | Path | Description | Auth |
|---|---|---|---|
| GET | /api/v1/privileges | List all privileges | MODERATOR+ |
| GET | /api/v1/privileges/{id} | Get a privilege by id | MODERATOR+ |
| POST | /api/v1/privileges | Create a privilege | MODERATOR+ |
| PUT | /api/v1/privileges/{id} | Update a privilege | MODERATOR+ |
| DELETE | /api/v1/privileges/{id} | Soft delete a privilege | MODERATOR+ |

## Modules

Modules CRUD accepts optional `privilegeIds[]`; responses include each module's privileges (id, name, code, status).

| Method | Path | Description | Auth |
|---|---|---|---|
| GET | /api/v1/modules | List all modules (with privileges) | MODERATOR+ |
| GET | /api/v1/modules/{id} | Get a module by id (with privileges) | MODERATOR+ |
| POST | /api/v1/modules | Create a module (optionally map privileges) | MODERATOR+ |
| PUT | /api/v1/modules/{id} | Update a module (optionally replace privilege mapping) | MODERATOR+ |
| DELETE | /api/v1/modules/{id} | Soft delete a module | MODERATOR+ |

## Screens

A screen is saved by referencing existing modules: `moduleIds: [Long]`. Modules are created through `POST /api/v1/modules` (optionally with `screensId`); the screen does not create modules inline.

- `moduleIds` is required on create and cannot be empty; on `PUT` it is optional (`null` keeps the current links, `[]` is rejected).
- Unknown ids → `404`; duplicate ids → `409`; a module already linked to another screen → `409`.
- On `PUT`, modules removed from `moduleIds` are unassigned (`screens_id = NULL`), never deleted.
- Responses return `modules[]` with the full module object (`id`, `name`, `code`, `status`, `screensId`, `privileges`).

| Method | Path | Description | Auth |
|---|---|---|---|
| GET | /api/v1/screens | List all screens (with modules) | Required |
| GET | /api/v1/screens/{id} | Get a screen by id (with modules) | Required |
| POST | /api/v1/screens | Create a screen and link existing modules | Required |
| PUT | /api/v1/screens/{id} | Update a screen and its module links | Required |
| DELETE | /api/v1/screens/{id} | Soft delete a screen | Required |

## Endpoints

`POST /api/v1/endpoints` (saveEndpoint) accepts an optional `modulePrivileges[]` of `{ moduleId, privilegeId }` pairs and links the endpoint to each module+privilege pair via `modules_privileges_mapping_endpoints_mapping`. Responses include the mapped pairs (module/privilege id, name, code).

An endpoint is identified by `(url_pattern, http_method)`; `name` and `code` are globally unique. `http_method` accepts GET/POST/PUT/PATCH/DELETE/HEAD/OPTIONS (case-insensitive, stored uppercase). Invalid or oversized fields return `400` with a `GlobalApiResponse`; duplicates return `409`.

| Method | Path | Description | Auth |
|---|---|---|---|
| GET | /api/v1/endpoints | List all endpoints | Required |
| GET | /api/v1/endpoints/{id} | Get an endpoint by id | Required |
| POST | /api/v1/endpoints | Save an endpoint (optionally map module+privilege pairs) | Required |
| PUT | /api/v1/endpoints/{id} | Update an endpoint | Required |
| DELETE | /api/v1/endpoints/{id} | Soft delete an endpoint, deactivates its mappings; returns 200 + GlobalApiResponse | Required |

## User Management

Since `User extends Employee` (unified `/users` surface), create/update payloads carry an optional nested `employeeProfile`; providing it fills the employee profile fields on the account. Response `UserResponse` exposes `isEmployee` plus a nullable `employeeProfile`.

| Method | Path | Description | Auth |
|---|---|---|---|
| GET | /api/v1/users | List all users | Required |
| GET | /api/v1/users/{id} | Get a user by id | Required |
| POST | /api/v1/users | Create a user (optionally with employee profile) | Required |
| PUT | /api/v1/users/{id} | Update a user (optionally fill employee profile) | Required |
| PUT | /api/v1/users/{id}/roles | Replace a user's roles | Required |
| DELETE | /api/v1/users/{id} | Delete a user | Required |

## Audit Trail

| Method | Path | Description | Auth |
|---|---|---|---|
| GET | /api/v1/audit/{entityName}/{id} | Revision history for an entity instance | Required |