# 2026-11-30 — A screen must have at least one module

> **Superseded (2026-12-02):** the payload changed from an inline `modules[]` object array to `moduleIds[]`. The "screen needs at least one module" rule still applies. See `2026-12-02-screens-reference-module-ids.md`.

## What was done

- `POST /api/v1/screens` now requires a non-empty `modules` array. A body such as `{"name":"DELETE","code":"DELETE","status":"ACTIVE"}` is rejected with `400` instead of inserting a screen with zero modules.
- `PUT /api/v1/screens/{id}` keeps the existing "omit `modules` to leave mappings untouched" behaviour, but an explicit `"modules": []` is rejected.
- Nested module validation is now actually applied (`@Valid` on the list), so `ModuleRequest.name` / `code` `@NotBlank` rules run; previously they were silently ignored.
- Removed the bogus `screens` row (`DELETE` / `DELETE`) that had been created without modules.

## Files touched

- `backend/src/main/java/com/sagar/hr/screens/dto/request/CreateScreensRequest.java` — `@NotEmpty` + `@Valid` on `modules`
- `backend/src/main/java/com/sagar/hr/screens/dto/request/UpdateScreensRequest.java` — `@Size(min = 1)` + `@Valid` on `modules`
- `backend/src/main/java/com/sagar/hr/screens/service/ScreensServiceImpl.java` — `validateModules` now throws instead of silently returning when the list is null/empty
- `backend/src/test/java/com/sagar/hr/screens/service/ScreensServiceImplTest.java` — new (6 tests)
- `backend/src/test/java/com/sagar/hr/screens/controller/ScreensControllerTest.java` — new (6 tests)

## Rationale

A screen without modules cannot be used by the module/privilege mapping, so it was pure orphan data. The rule is enforced twice: Bean Validation at the HTTP boundary (400 with a field message via `GlobalExceptionHandler`) and a service guard for internal callers.

## Notes

- `ScreensController.delete` still returns `204` with a body, which Spring drops. It should be switched to `ControllerUtil.ok("Screen deleted", null)` like `EndpointController`, but that was left out of this change.
- The running IntelliJ instance must be restarted to pick up the new validation.
