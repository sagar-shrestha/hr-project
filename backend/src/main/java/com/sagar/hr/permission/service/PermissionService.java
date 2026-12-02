package com.sagar.hr.permission.service;

import com.sagar.hr.modules.entity.Modules;
import com.sagar.hr.modules.exception.ModulesNotFoundException;
import com.sagar.hr.modules.repository.ModulesRepository;
import com.sagar.hr.permission.dto.request.CreatePermissionRequest;
import com.sagar.hr.permission.dto.request.ModulePrivilegeMappingRequest;
import com.sagar.hr.permission.dto.request.UpdatePermissionRequest;
import com.sagar.hr.permission.dto.response.PermissionResponse;
import com.sagar.hr.permission.entity.ModulesPrivilegesMappingPermission;
import com.sagar.hr.permission.mapper.PermissionMapper;
import com.sagar.hr.permission.repository.PermissionRepository;
import com.sagar.hr.privileges.entity.Privileges;
import com.sagar.hr.privileges.exception.PrivilegesNotFoundException;
import com.sagar.hr.privileges.repository.PrivilegesRepository;
import com.sagar.hr.security.model.Permission;
import com.sagar.hr.util.enums.Status;
import com.sagar.hr.util.exception.AlreadyInUseException;
import com.sagar.hr.util.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionRepository permissionRepository;
    private final PermissionMapper permissionMapper;
    private final ModulesRepository modulesRepository;
    private final PrivilegesRepository privilegesRepository;
    private final PermissionEndpointService permissionEndpointService;

    @Transactional(readOnly = true)
    public List<PermissionResponse> findAll() {
        return permissionRepository.findAll().stream()
                .map(permissionMapper::toResponse)
                .toList();
    }

    @Transactional
    public PermissionResponse create(CreatePermissionRequest request) {
        validateUnique(request.getName(), request.getCode(), null);
        List<ResolvedMapping> mappings = resolveMappings(request.getModulePrivileges());
        Permission permission = permissionRepository.save(Permission.builder()
                .name(request.getName())
                .code(request.getCode())
                .status(request.getStatus() != null ? request.getStatus() : Status.ACTIVE)
                .build());
        attachMappings(permission, mappings);
        log.info("Permission created with id: {} ({} module-privilege mapping(s))",
                permission.getId(), mappings.size());
        return permissionMapper.toResponse(permission);
    }

    @Transactional
    public PermissionResponse update(Long id, UpdatePermissionRequest request) {
        Permission permission = getEntity(id);
        validateUnique(request.getName(), request.getCode(), id);
        permission.setName(request.getName());
        permission.setCode(request.getCode());
        permission.setStatus(request.getStatus() != null ? request.getStatus() : permission.getStatus());
        if (request.getModulePrivileges() != null) {
            List<ResolvedMapping> mappings = resolveMappings(request.getModulePrivileges());
            permission.getModulePrivileges().clear();
            // flush the deletes before the same (permission, module, privilege) rows are re-inserted
            permissionRepository.saveAndFlush(permission);
            attachMappings(permission, mappings);
        }
        log.info("Permission updated with id: {}", id);
        return permissionMapper.toResponse(permissionRepository.save(permission));
    }

    @Transactional
    public void deleteById(Long id) {
        if (!permissionRepository.existsById(id)) {
            throw new NotFoundException("Permission not found with id: " + id);
        }
        permissionRepository.deletePermissionsById(id);
        log.info("Permission deleted with id: {}", id);
    }

    private Permission getEntity(Long id) {
        return permissionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Permission not found with id: " + id));
    }

    private List<ResolvedMapping> resolveMappings(List<ModulePrivilegeMappingRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }
        Set<String> seen = new HashSet<>();
        for (ModulePrivilegeMappingRequest request : requests) {
            String key = request.getModuleId() + ":" + request.getPrivilegeId();
            if (!seen.add(key)) {
                throw new AlreadyInUseException("Duplicate module-privilege pair in request: " + key);
            }
        }

        List<ResolvedMapping> resolved = new ArrayList<>();
        for (ModulePrivilegeMappingRequest request : requests) {
            Modules module = modulesRepository.findById(request.getModuleId())
                    .orElseThrow(() -> new ModulesNotFoundException(
                            "Module not found with id: " + request.getModuleId()));
            Privileges privilege = privilegesRepository.findById(request.getPrivilegeId())
                    .orElseThrow(() -> new PrivilegesNotFoundException(
                            "Privilege not found with id: " + request.getPrivilegeId()));

            boolean supported = module.getPrivileges().stream()
                    .anyMatch(existing -> existing.getId().equals(privilege.getId()));
            if (!supported) {
                throw new IllegalArgumentException("Module '" + module.getName()
                        + "' does not support privilege '" + privilege.getName() + "'");
            }
            resolved.add(new ResolvedMapping(module, privilege,
                    request.getEndpoints() == null ? null : request.getEndpoints().trim()));
        }
        return resolved;
    }

    private void attachMappings(Permission permission, List<ResolvedMapping> mappings) {
        for (ResolvedMapping mapping : mappings) {
            permission.getModulePrivileges().add(ModulesPrivilegesMappingPermission.builder()
                    .permission(permission)
                    .modules(mapping.module())
                    .privileges(mapping.privilege())
                    .endpoints(mapping.endpoints())
                    .build());
            permissionEndpointService.sync(mapping.module(), mapping.privilege(), mapping.endpoints());
        }
    }

    private void validateUnique(String name, String code, Long currentId) {
        permissionRepository.findByName(name)
                .filter(p -> isDifferentPermission(p, currentId))
                .ifPresent(p -> {
                    throw new AlreadyInUseException("Permission name is already taken: " + name);
                });
        permissionRepository.findByCode(code)
                .filter(p -> isDifferentPermission(p, currentId))
                .ifPresent(p -> {
                    throw new AlreadyInUseException("Permission code is already taken: " + code);
                });
    }

    private boolean isDifferentPermission(Permission permission, Long currentId) {
        return !permission.getId().equals(currentId);
    }

    private record ResolvedMapping(Modules module, Privileges privilege, String endpoints) {
    }
}
