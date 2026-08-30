# 2026-09-03 — Move User entity + repository into usermanagement module

## What was done

- Moved the `User` entity from `com.sagar.hr.employee.entity` to `com.sagar.hr.usermanagement.entity`. It still extends `employee.entity.Employee` (SINGLE_TABLE subclass, `@DiscriminatorValue("USER")`); the `users` table, entity name `User`, and Envers shape are unchanged — no migration.
- Created `com.sagar.hr.usermanagement.repository.UserRepository` (`JpaRepository<User, Long>`) with derived `findByUsername`, `findByEmail`, `existsByUsername`, `existsByEmail`. A subclass-typed repository auto-restricts to `user_type='USER'`, matching the previous JPQL semantics.
- `EmployeeRepository` trimmed to Employee-only queries: profile finders (`findByEmployeeCode/CitizenshipNumber/PanNumber`), `existsByIdAndActiveIsTrue`, TYPE-filtered `findAllEmployees`/`findEmployeeById`, and legacy native `promoteToEmployee`. Removed the five `User`-typed login methods.
- Retargeted consumers to `UserRepository` / `usermanagement.entity.User`:
  - `UserService` injects `UserRepository`; `getAllUsers()` = `userRepository.findAll()` (no `instanceof` filter needed).
  - `UserDetailsServiceImpl` injects `UserRepository`; `loadUserByUsername` via `userRepository.findByUsername`.
  - `LeaveRequestServiceImpl` injects `UserRepository`; `findUserById` → `findById`.
  - `UserDetailsImpl`, `AuditService`, `LeaveRequest`, `LeaveBalance`, `UserMapper` import `usermanagement.entity.User`.
- `Employee.java` javadoc now refers to `User` by prose (no code reference to avoid a package cycle).

## Files touched

- `usermanagement/entity/User.java` (new home), `employee/entity/User.java` (deleted)
- `usermanagement/repository/UserRepository.java` (new)
- `employee/repository/EmployeeRepository.java` (trimmed to Employee queries)
- `usermanagement/service/UserService.java`, `usermanagement/mapper/UserMapper.java`
- `security/services/UserDetailsServiceImpl.java`, `security/services/UserDetailsImpl.java`
- `leave/service/LeaveRequestServiceImpl.java`, `leave/entity/LeaveRequest.java`, `leave/entity/LeaveBalance.java`
- `audit/service/AuditService.java`
- `employee/entity/Employee.java` (javadoc only)

## Rationale

The `User` account domain belongs to the `usermanagement` feature (which already owned its controller/service/mapper/DTOs). Giving it an entity + repository keeps the feature module self-contained and removes `User`-typed queries from the `EmployeeRepository`.

## Notes

- Package coupling introduced (compile-only, no bean cycle): `security.services → usermanagement.repository` and `usermanagement.service → security.services`.
- Discovery is via the `com.sagar.hr` base-package scan (`@SpringBootApplication`); no scan config change needed.

## Verification

- `mvn -o clean compile` → BUILD SUCCESS.
