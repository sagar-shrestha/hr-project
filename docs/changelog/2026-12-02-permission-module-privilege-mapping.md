# 2026-12-02 — Permissions mapped to modules+privileges, endpoints created from the mapping

## What was done

- New table `modules_privileges_mapping_permission_mapping` (M:N between `permissions` and `modules_privileges_mapping` pairs) with an `endpoints VARCHAR(1000)` column holding a comma-separated `METHOD:PATH` list, plus `_AUD` audit table and indexes.
- `POST/PUT /api/v1/permissions` now accept `modulePrivileges: [{ moduleId, privilegeId, endpoints }]`; `GET` returns `modulePrivileges[]` with module/privilege id, name, code and the endpoints text.
- Saving a mapping validates the pair (must exist in `modules_privileges_mapping`), rejects duplicate pairs in one request (`409`), and upserts each `METHOD:PATH` entry into `endpoints`, linking it to the pair through `modules_privileges_mapping_endpoints_mapping`. Endpoint code is generated as `MODULE_PRIV_METHOD` (≤20 chars, `_2`, `_3` on collision), name as `Module Privilege METHOD`.
- Validation runs **before** the permission is persisted, so an invalid mapping never creates a permission row.
- `PUT` with `modulePrivileges: null` keeps the current mappings; `[]` is rejected; a list replaces the mappings (old mapping rows deleted, endpoint rows kept — they belong to the pair and may be shared).
- `DELETE /permissions/{id}` cascades the mapping rows (JPA `cascade = ALL, orphanRemoval = true`).

## Files touched

- `backend/src/main/resources/db/migration/V37__Create_Modules_Privileges_Permission_Mapping_Table.sql` — new
- `backend/src/main/java/com/sagar/hr/permission/entity/ModulesPrivilegesMappingPermission.java` — new audited entity
- `backend/src/main/java/com/sagar/hr/security/model/Permission.java` — `modulePrivileges` one-to-many
- `.../permission/dto/request/ModulePrivilegeMappingRequest.java` — new
- `.../permission/dto/request/CreatePermissionRequest.java` / `UpdatePermissionRequest.java` — `modulePrivileges`
- `.../permission/dto/response/ModulePrivilegeMappingResponse.java` — new
- `.../permission/dto/response/PermissionResponse.java` — mapping list
- `.../permission/mapper/PermissionMapper.java` — mapping projection
- `.../permission/service/PermissionEndpointService.java` — new: parse `METHOD:PATH`, upsert endpoints, link to pair
- `.../permission/service/PermissionService.java` — resolve/attach mappings, validation ordering, update semantics
- `.../permission/controller/PermissionController.java` — PUT endpoint, 200 delete (from the previous change)
- tests: `PermissionServiceTest` (10), `PermissionEndpointServiceTest` (9), `PermissionControllerTest` (12)

## Verification

Live run against `auth_db` v37:
```
POST /privileges VIEW -> 1, DELETE -> 2
POST /modules Employee privilegeIds=[1] -> module 1 (pair EMPLOYEE/VIEW)
POST /permissions {modulePrivileges:[{1,1,"GET:/api/v1/employees,POST:/api/v1/employees"}]}
     -> 201, mapping=1, endpoints text stored
     -> endpoints created: EMPLOYEE_VIEW_GET, EMPLOYEE_VIEW_POST
     -> pair-endpoint link rows created for both
Unsupported pair -> 400 "Module 'Employee' does not support privilege 'Delete'"
Unknown module  -> 404 "Module not found with id: 99999"
Duplicate pair  -> 409 "Duplicate module-privilege pair in request: 1:1"
PUT (GET only)  -> 200, mapping replaced, audit DEL + ADD recorded
DELETE permission -> 200, mapping rows cascaded to 0
```

## Notes

- `endpoints` text is documentation of what the permission declares; the durable endpoint↔pair links live in `modules_privileges_mapping_endpoints_mapping`.
- The mapping is metadata for traceability — authorization still only requires an authenticated user (`SecurityConfig`), as before.
- Modules/privileges must exist before a permission can be mapped; the live DB is currently reset to the 2 seeded permissions and no modules/privileges.
