# 2026-12-02 — Permission status

## What was done

- `Permission` now has a proper status field: `@Enumerated(EnumType.STRING)`, `@Column(nullable = false, length = 20)`, `@Builder.Default private Status status = Status.ACTIVE`.
  The previous declaration `@Column(nullable = false, unique = true)` would have failed on the second row (only one permission per status) and had no `@Enumerated` (ordinal mapping) and no DB column.
- New migration `V36__Add_Status_To_Permissions.sql`: adds `permissions.status` (`NOT NULL DEFAULT 'ACTIVE'`), `permissions_AUD.status`, and `idx_permissions_status`. Existing seeded permissions become `ACTIVE`; no seed changes needed.
- `CreatePermissionRequest` accepts optional `status`; new `UpdatePermissionRequest` and `PUT /api/v1/permissions/{id}` allow changing it (omitted = keep current).
- `PermissionResponse` / `PermissionMapper` expose `status`.
- `PermissionService` now builds entities with the builder, defaults status to `ACTIVE`, and rejects duplicate **code** as well as duplicate name (previously a duplicate code surfaced as a 500 from the DB constraint).
- `DELETE /api/v1/permissions/{id}` now returns `200` with a `GlobalApiResponse` instead of `204` (whose body Spring drops).
- Added `PermissionServiceTest` and `PermissionControllerTest`.

## Files touched

- `backend/src/main/java/com/sagar/hr/security/model/Permission.java` — status mapping
- `backend/src/main/resources/db/migration/V36__Add_Status_To_Permissions.sql` — new
- `backend/src/main/java/com/sagar/hr/permission/repository/PermissionRepository.java` — `findByCode`
- `backend/src/main/java/com/sagar/hr/permission/dto/request/CreatePermissionRequest.java` — optional status
- `backend/src/main/java/com/sagar/hr/permission/dto/request/UpdatePermissionRequest.java` — new
- `backend/src/main/java/com/sagar/hr/permission/dto/response/PermissionResponse.java` — status
- `backend/src/main/java/com/sagar/hr/permission/mapper/PermissionMapper.java` — status
- `backend/src/main/java/com/sagar/hr/permission/service/PermissionService.java` — create/update/delete rules
- `backend/src/main/java/com/sagar/hr/permission/controller/PermissionController.java` — PUT + 200 delete
- `backend/src/test/java/com/sagar/hr/permission/` — new controller + service tests

## Verification

- Unit tests: 16 permission tests (8 controller, 8 service) green.
- Live run: `GET /permissions` returns seeded permissions with `status=ACTIVE`; `POST` with `status=INACTIVE` → 201; duplicate code → 409; `PUT` → `ACTIVE` → 200; `DELETE` → 200. `flyway_schema_history` at v36, `permissions_AUD` records `INACTIVE` → `ACTIVE` → delete revisions, proving Envers writes the new column.

## Notes

- Authorization behaviour is unchanged: `UserDetailsServiceImpl` still grants all permissions regardless of status. Filtering to `ACTIVE` only would be a deliberate security change, left for a separate decision.
- `V36` reads/writes `permissions_AUD`; on a database that already applied it, no repair is needed (new version, not an edit).
- Frontend `permission.service.ts` still works (extra field ignored); its create form omits `code`, which the backend requires — separate issue.
