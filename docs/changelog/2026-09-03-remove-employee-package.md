# 2026-09-03 — Remove the com.sagar.hr.employee package

## What was done

- Deleted the entire `com.sagar.hr.employee` backend package (controller, service + impl, repository, mapper, exception, and request/response DTOs) after confirming nothing outside it referenced any of its classes.
- Removed the read-only `/api/v1/employees` (GET list) and `/api/v1/employees/{id}` (GET by id) endpoints.
- Removed `EmployeeRepository` (profile finders, `existsByIdAndActiveIsTrue`, TYPE-filtered `findAllEmployees`/`findEmployeeById`, and the legacy native `promoteToEmployee`).

## Files touched

- Deleted `backend/src/main/java/com/sagar/hr/employee/` (whole package, 9 files).
- `docs/api/Readme.md` — removed the Employees API section; fixed stale "Employee extends User" phrasing to "User extends Employee".
- `docs/architecture/Readme.md`, `docs/features/employee-user/Readme.md` — updated to reflect the single `usermanagement` module and removed `/api/v1/employees` references.
- `.opencode/skills/agents/backend-engineer-memory.json` — updated to the current layout.

## Rationale

After V33, employees and login accounts share the single `users` table (`User extends Employee`, `user_type` discriminator). The `Employee` entity was already moved to `com.sagar.hr.usermanagement.entity`, leaving `com.sagar.hr.employee` as only a redundant read-only API surface. All profile/employee data is now managed exclusively through `/api/v1/users` (+ nested `employeeProfile`).

## Notes

- The Angular Employees page/route/service still points at `/api/v1/employees` and will 404 until repointed to `/api/v1/users` (deferred by choice).

## Verification

- `mvn -o clean compile` → BUILD SUCCESS.
- Grep confirms zero remaining `com.sagar.hr.employee.*` references in `backend/src`.
