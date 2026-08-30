# 2026-11-29 — Endpoint save/update/delete hardening

## What was done

- `PUT /api/v1/endpoints/{id}` no longer writes a `NULL` status: an omitted `status` keeps the current value (previously it caused a `NOT NULL` violation → 500).
- Request DTOs now length-validate name/code/urlPattern/httpMethod against their DB columns and restrict `httpMethod` to GET/POST/PUT/PATCH/DELETE/HEAD/OPTIONS.
- `GlobalExceptionHandler` now maps `MethodArgumentNotValidException` to `400` with a `GlobalApiResponse` listing `field: message` pairs, so validation errors stop leaking Spring's default error body.
- `AlreadyInUseException` responses now report `httpStatus = 409` in the body (was `226 IM_USED` while the HTTP status was 409).
- Soft delete now goes through the JPA entity (`status = INACTIVE`, `active = false`, linked mappings deactivated) instead of a native update, so Envers revisions and `updated_at`/`updated_by` are written.
- Read/update/delete lookups only consider active rows: soft-deleted endpoints return 404 and disappear from the list.
- Endpoint identity changed from `url_pattern` alone to `(url_pattern, http_method)`: `GET /api/v1/x` and `POST /api/v1/x` can both be registered.
- `DELETE /api/v1/endpoints/{id}` now returns `200` with a `GlobalApiResponse` body instead of `204` (a 204 must not carry a body, so clients received an empty response).
- Added controller slice tests and service unit tests for save/update/delete.
- Boot blocker fixed: `User` is now `@Audited`. Envers rejected `LeaveRequest.approvedBy` because the target entity was not audited, so the application could not start; `users_AUD` already carried `username`/`email`/`password`, so the annotation was missing rather than the schema.

## Files touched

- `backend/src/main/java/com/sagar/hr/endpoint/controller/EndpointController.java` — delete returns `200` + envelope
- `backend/src/main/java/com/sagar/hr/endpoint/service/EndpointServiceImpl.java` — status fallback, method normalization, active-only lookups, entity-based soft delete, composite uniqueness check
- `backend/src/main/java/com/sagar/hr/endpoint/repository/EndpointRepository.java` — added `findByUrlPatternAndHttpMethod`, `findAllByActiveTrue`, `findByIdAndActiveTrue`; removed the native soft-delete query
- `backend/src/main/java/com/sagar/hr/endpoint/entity/Endpoint.java` — `urlPattern` no longer column-unique (composite constraint in DB)
- `backend/src/main/java/com/sagar/hr/endpoint/dto/request/CreateEndpointRequest.java` — `@Size` + `@Pattern`
- `backend/src/main/java/com/sagar/hr/endpoint/dto/request/UpdateEndpointRequest.java` — `@Size` + `@Pattern`
- `backend/src/main/java/com/sagar/hr/util/handler/GlobalExceptionHandler.java` — validation handler, 409 body fix
- `backend/src/main/resources/db/migration/V35__Endpoint_Unique_Path_And_Method.sql` — new migration
- `backend/src/test/java/com/sagar/hr/endpoint/controller/EndpointControllerTest.java` — new (13 tests)
- `backend/src/test/java/com/sagar/hr/endpoint/service/EndpointServiceImplTest.java` — new (9 tests)
- `docs/features/endpoint/Readme.md`, `docs/api/Readme.md`, `docs/database/Readme.md` — updated

## Rationale

The controller shape was already consistent, but update could produce a 500 on a missing status, delete silently bypassed auditing and was invisible to the API layer, and delete responses could not be parsed because 204 drops the body. Tightening DTO validation and mapping validation errors keeps bad payloads (and DB-length overflows) out of the persistence layer. Making `(path, method)` the identity matches how the endpoint registry is actually consumed.

## Notes

- Tests run with JDK 17 (`C:\Users\suroj\.jdks\corretto-17.0.19`); the default JDK 25 on this machine cannot run Lombok 1.18.30, so `mvn` fails at compile time before these changes as well.
- Live verification against Docker PostgreSQL/Redis (backend on 8080) passed: login `200`, protected `/users` `200`, create `201`, same path with a different method `201`, duplicate `409`, invalid method `400`, update without `status` `200` and status preserved, soft delete `200` with body, deleted endpoint `404` and absent from the list. `endpoints_AUD` recorded ADD/MOD revisions for create/update/delete, confirming soft delete is audited.
- Pre-existing issue found while booting: `V33__Merge_Employees_Into_Users.sql` selects `employees.nid_number`, a column no earlier migration creates, so a database migrated from scratch cannot reach V34+. Fixed on 2026-11-30 by adding the column defensively inside V33 — see `docs/changelog/2026-11-30-fix-v33-fresh-database-migration.md` and ADR `0003-edit-broken-v33-migration.md`.
