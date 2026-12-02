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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private ModulesRepository modulesRepository;

    @Mock
    private PrivilegesRepository privilegesRepository;

    @Mock
    private PermissionEndpointService permissionEndpointService;

    private PermissionService permissionService;

    private Privileges viewPrivilege;

    @BeforeEach
    void setUp() {
        permissionService = new PermissionService(permissionRepository, new PermissionMapper(),
                modulesRepository, privilegesRepository, permissionEndpointService);
        viewPrivilege = Privileges.builder().id(10L).name("View").code("VIEW").status(Status.ACTIVE).build();
    }

    private Modules module(boolean withViewPrivilege) {
        Set<Privileges> privileges = withViewPrivilege
                ? new HashSet<>(Set.of(viewPrivilege))
                : new HashSet<>();
        return Modules.builder()
                .id(1L)
                .name("Employee")
                .code("EMPLOYEE")
                .status(Status.ACTIVE)
                .privileges(privileges)
                .build();
    }

    private ModulePrivilegeMappingRequest mappingRequest(Long moduleId, Long privilegeId, String endpoints) {
        return ModulePrivilegeMappingRequest.builder()
                .moduleId(moduleId)
                .privilegeId(privilegeId)
                .endpoints(endpoints)
                .build();
    }

    private CreatePermissionRequest createRequest(List<ModulePrivilegeMappingRequest> mappings) {
        return CreatePermissionRequest.builder()
                .name("View Employee")
                .code("EMPLOYEE_VIEW")
                .status(Status.ACTIVE)
                .modulePrivileges(mappings)
                .build();
    }

    private UpdatePermissionRequest updateRequest(List<ModulePrivilegeMappingRequest> mappings) {
        return UpdatePermissionRequest.builder()
                .name("View Employee")
                .code("EMPLOYEE_VIEW")
                .status(Status.ACTIVE)
                .modulePrivileges(mappings)
                .build();
    }

    private Permission existingPermission(Modules module, Privileges privilege) {
        Permission permission = Permission.builder()
                .id(1L)
                .name("View Employee")
                .code("EMPLOYEE_VIEW")
                .status(Status.ACTIVE)
                .build();
        permission.setModulePrivileges(new ArrayList<>(List.of(
                ModulesPrivilegesMappingPermission.builder()
                        .id(100L)
                        .permission(permission)
                        .modules(module)
                        .privileges(privilege)
                        .endpoints("GET:/api/v1/employees")
                        .build())));
        return permission;
    }

    private void stubUniqueChecksEmpty() {
        when(permissionRepository.findByName("View Employee")).thenReturn(Optional.empty());
        when(permissionRepository.findByCode("EMPLOYEE_VIEW")).thenReturn(Optional.empty());
    }

    // ---------------------------------------------------------------- create

    @Test
    @DisplayName("create saves the permission together with its module-privilege mapping")
    void create_savesPermissionWithMapping() {
        stubUniqueChecksEmpty();
        Modules module = module(true);
        when(modulesRepository.findById(1L)).thenReturn(Optional.of(module));
        when(privilegesRepository.findById(10L)).thenReturn(Optional.of(viewPrivilege));
        when(permissionRepository.save(any(Permission.class))).thenAnswer(invocation -> {
            Permission toSave = invocation.getArgument(0);
            toSave.setId(1L);
            return toSave;
        });

        PermissionResponse response = permissionService.create(createRequest(
                List.of(mappingRequest(1L, 10L, "GET:/api/v1/employees"))));

        assertThat(response.getStatus()).isEqualTo(Status.ACTIVE);
        assertThat(response.getModulePrivileges()).hasSize(1);
        assertThat(response.getModulePrivileges().get(0).getModuleCode()).isEqualTo("EMPLOYEE");
        assertThat(response.getModulePrivileges().get(0).getPrivilegeCode()).isEqualTo("VIEW");
        assertThat(response.getModulePrivileges().get(0).getEndpoints()).isEqualTo("GET:/api/v1/employees");
        verify(permissionEndpointService).sync(module, viewPrivilege, "GET:/api/v1/employees");
    }

    @Test
    @DisplayName("create rejects an unknown module")
    void create_throwsWhenModuleMissing() {
        stubUniqueChecksEmpty();
        when(modulesRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> permissionService.create(createRequest(
                List.of(mappingRequest(99L, 10L, null)))))
                .isInstanceOf(ModulesNotFoundException.class)
                .hasMessageContaining("99");

        verify(permissionRepository, never()).save(any());
    }

    @Test
    @DisplayName("create rejects an unknown privilege")
    void create_throwsWhenPrivilegeMissing() {
        stubUniqueChecksEmpty();
        when(modulesRepository.findById(1L)).thenReturn(Optional.of(module(true)));
        when(privilegesRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> permissionService.create(createRequest(
                List.of(mappingRequest(1L, 99L, null)))))
                .isInstanceOf(PrivilegesNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("create rejects a privilege the module does not support")
    void create_throwsWhenPairIsNotSupported() {
        stubUniqueChecksEmpty();
        when(modulesRepository.findById(1L)).thenReturn(Optional.of(module(false)));
        when(privilegesRepository.findById(10L)).thenReturn(Optional.of(viewPrivilege));

        assertThatThrownBy(() -> permissionService.create(createRequest(
                List.of(mappingRequest(1L, 10L, null)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not support privilege");

        verify(permissionEndpointService, never()).sync(any(), any(), any());
    }

    @Test
    @DisplayName("create rejects duplicate module-privilege pairs in one request")
    void create_rejectsDuplicatePairs() {
        stubUniqueChecksEmpty();

        assertThatThrownBy(() -> permissionService.create(createRequest(List.of(
                mappingRequest(1L, 10L, null),
                mappingRequest(1L, 10L, null)))))
                .isInstanceOf(AlreadyInUseException.class)
                .hasMessageContaining("Duplicate module-privilege pair");
    }

    @Test
    @DisplayName("create rejects a duplicate code")
    void create_rejectsDuplicateCode() {
        when(permissionRepository.findByName("View Employee")).thenReturn(Optional.empty());
        when(permissionRepository.findByCode("EMPLOYEE_VIEW")).thenReturn(Optional.of(Permission.builder()
                .id(5L).name("Other").code("EMPLOYEE_VIEW").status(Status.ACTIVE).build()));

        assertThatThrownBy(() -> permissionService.create(createRequest(
                List.of(mappingRequest(1L, 10L, null)))))
                .isInstanceOf(AlreadyInUseException.class)
                .hasMessageContaining("code");

        verify(permissionRepository, never()).save(any());
    }

    // ---------------------------------------------------------------- update

    @Test
    @DisplayName("update without modulePrivileges keeps the existing mappings")
    void update_keepsMappingsWhenOmitted() {
        Modules module = module(true);
        Permission permission = existingPermission(module, viewPrivilege);
        when(permissionRepository.findById(1L)).thenReturn(Optional.of(permission));
        stubUniqueChecksEmpty();
        when(permissionRepository.save(permission)).thenReturn(permission);

        PermissionResponse response = permissionService.update(1L, updateRequest(null));

        assertThat(response.getModulePrivileges()).hasSize(1);
        assertThat(response.getModulePrivileges().get(0).getPrivilegeCode()).isEqualTo("VIEW");
        verify(permissionEndpointService, never()).sync(any(), any(), any());
    }

    @Test
    @DisplayName("update replaces the mappings when modulePrivileges is provided")
    void update_replacesMappings() {
        Modules module = module(true);
        Permission permission = existingPermission(module, viewPrivilege);
        when(permissionRepository.findById(1L)).thenReturn(Optional.of(permission));
        stubUniqueChecksEmpty();
        when(permissionRepository.saveAndFlush(permission)).thenReturn(permission);
        when(permissionRepository.save(permission)).thenReturn(permission);
        when(modulesRepository.findById(1L)).thenReturn(Optional.of(module));
        when(privilegesRepository.findById(10L)).thenReturn(Optional.of(viewPrivilege));

        PermissionResponse response = permissionService.update(1L, updateRequest(
                List.of(mappingRequest(1L, 10L, "GET:/api/v1/employees/new"))));

        assertThat(response.getModulePrivileges()).hasSize(1);
        assertThat(response.getModulePrivileges().get(0).getEndpoints()).isEqualTo("GET:/api/v1/employees/new");
        verify(permissionEndpointService).sync(module, viewPrivilege, "GET:/api/v1/employees/new");
    }

    @Test
    @DisplayName("update of an unknown id throws NotFoundException")
    void update_throwsNotFound() {
        when(permissionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> permissionService.update(99L, updateRequest(null)))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");

        verify(permissionRepository, never()).save(any());
    }

    @Test
    @DisplayName("delete of an unknown id throws NotFoundException")
    void delete_throwsNotFound() {
        when(permissionRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> permissionService.deleteById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
    }
}
