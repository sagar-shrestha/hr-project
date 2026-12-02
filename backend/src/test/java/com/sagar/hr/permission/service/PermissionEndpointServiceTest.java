package com.sagar.hr.permission.service;

import com.sagar.hr.endpoint.entity.Endpoint;
import com.sagar.hr.endpoint.entity.ModulesPrivilegesMappingEndpoints;
import com.sagar.hr.endpoint.repository.EndpointRepository;
import com.sagar.hr.endpoint.repository.ModulesPrivilegesMappingEndpointsRepository;
import com.sagar.hr.modules.entity.Modules;
import com.sagar.hr.privileges.entity.Privileges;
import com.sagar.hr.util.enums.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionEndpointServiceTest {

    @Mock
    private EndpointRepository endpointRepository;

    @Mock
    private ModulesPrivilegesMappingEndpointsRepository pairEndpointRepository;

    private PermissionEndpointService permissionEndpointService;

    private Modules module;
    private Privileges privilege;

    @BeforeEach
    void setUp() {
        permissionEndpointService = new PermissionEndpointService(endpointRepository, pairEndpointRepository);
        module = Modules.builder().id(1L).name("Employee").code("EMPLOYEE").status(Status.ACTIVE).build();
        privilege = Privileges.builder().id(10L).name("View").code("VIEW").status(Status.ACTIVE).build();
    }

    private Endpoint endpoint(Long id) {
        return Endpoint.builder()
                .id(id)
                .name("Employee View GET")
                .code("EMPLOYEE_VIEW_GET")
                .urlPattern("/api/v1/employees")
                .httpMethod("GET")
                .status(Status.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("sync creates a missing endpoint and links it to the pair")
    void sync_createsEndpointAndLink() {
        when(endpointRepository.findByUrlPatternAndHttpMethod("/api/v1/employees", "GET"))
                .thenReturn(Optional.empty());
        when(endpointRepository.save(any(Endpoint.class))).thenAnswer(invocation -> {
            Endpoint toSave = invocation.getArgument(0);
            toSave.setId(50L);
            return toSave;
        });
        when(pairEndpointRepository.existsByModulesIdAndPrivilegesIdAndEndpointId(1L, 10L, 50L))
                .thenReturn(false);

        permissionEndpointService.sync(module, privilege, "GET:/api/v1/employees");

        ArgumentCaptor<Endpoint> endpointCaptor = ArgumentCaptor.forClass(Endpoint.class);
        verify(endpointRepository).save(endpointCaptor.capture());
        assertThat(endpointCaptor.getValue().getUrlPattern()).isEqualTo("/api/v1/employees");
        assertThat(endpointCaptor.getValue().getHttpMethod()).isEqualTo("GET");
        assertThat(endpointCaptor.getValue().getCode()).isEqualTo("EMPLOYEE_VIEW_GET");

        ArgumentCaptor<ModulesPrivilegesMappingEndpoints> linkCaptor =
                ArgumentCaptor.forClass(ModulesPrivilegesMappingEndpoints.class);
        verify(pairEndpointRepository).save(linkCaptor.capture());
        assertThat(linkCaptor.getValue().getModules().getId()).isEqualTo(1L);
        assertThat(linkCaptor.getValue().getPrivileges().getId()).isEqualTo(10L);
        assertThat(linkCaptor.getValue().getEndpoint().getId()).isEqualTo(50L);
    }

    @Test
    @DisplayName("sync reuses an existing endpoint instead of creating a duplicate")
    void sync_reusesExistingEndpoint() {
        Endpoint existing = endpoint(50L);
        when(endpointRepository.findByUrlPatternAndHttpMethod("/api/v1/employees", "GET"))
                .thenReturn(Optional.of(existing));
        when(pairEndpointRepository.existsByModulesIdAndPrivilegesIdAndEndpointId(1L, 10L, 50L))
                .thenReturn(false);

        permissionEndpointService.sync(module, privilege, "GET:/api/v1/employees");

        verify(endpointRepository, never()).save(any());
        verify(pairEndpointRepository).save(any(ModulesPrivilegesMappingEndpoints.class));
    }

    @Test
    @DisplayName("sync does not duplicate an existing pair-endpoint link")
    void sync_skipsExistingLink() {
        when(endpointRepository.findByUrlPatternAndHttpMethod("/api/v1/employees", "GET"))
                .thenReturn(Optional.of(endpoint(50L)));
        when(pairEndpointRepository.existsByModulesIdAndPrivilegesIdAndEndpointId(1L, 10L, 50L))
                .thenReturn(true);

        permissionEndpointService.sync(module, privilege, "GET:/api/v1/employees");

        verify(pairEndpointRepository, never()).save(any());
    }

    @Test
    @DisplayName("sync adds a numeric suffix when the generated code is taken")
    void sync_generatesUniqueCode() {
        when(endpointRepository.findByUrlPatternAndHttpMethod("/api/v1/employees", "GET"))
                .thenReturn(Optional.empty());
        when(endpointRepository.findByCode("EMPLOYEE_VIEW_GET"))
                .thenReturn(Optional.of(endpoint(1L)));
        when(endpointRepository.findByCode("EMPLOYEE_VIEW_GET_2")).thenReturn(Optional.empty());
        when(endpointRepository.save(any(Endpoint.class))).thenAnswer(invocation -> {
            Endpoint toSave = invocation.getArgument(0);
            toSave.setId(51L);
            return toSave;
        });
        when(pairEndpointRepository.existsByModulesIdAndPrivilegesIdAndEndpointId(1L, 10L, 51L))
                .thenReturn(true);

        permissionEndpointService.sync(module, privilege, "GET:/api/v1/employees");

        ArgumentCaptor<Endpoint> captor = ArgumentCaptor.forClass(Endpoint.class);
        verify(endpointRepository).save(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo("EMPLOYEE_VIEW_GET_2");
    }

    @Test
    @DisplayName("sync processes several comma-separated entries")
    void sync_processesMultipleEntries() {
        when(endpointRepository.findByUrlPatternAndHttpMethod("/api/v1/employees", "GET"))
                .thenReturn(Optional.of(endpoint(50L)));
        when(endpointRepository.findByUrlPatternAndHttpMethod("/api/v1/employees", "POST"))
                .thenReturn(Optional.empty());
        when(endpointRepository.save(any(Endpoint.class))).thenAnswer(invocation -> {
            Endpoint toSave = invocation.getArgument(0);
            toSave.setId(52L);
            return toSave;
        });
        when(pairEndpointRepository.existsByModulesIdAndPrivilegesIdAndEndpointId(any(), any(), any()))
                .thenReturn(true);

        permissionEndpointService.sync(module, privilege, "GET:/api/v1/employees, POST:/api/v1/employees");

        verify(endpointRepository).save(any(Endpoint.class));
    }

    @Test
    @DisplayName("sync ignores an empty endpoints string")
    void sync_ignoresBlank() {
        permissionEndpointService.sync(module, privilege, "  ");
        permissionEndpointService.sync(module, privilege, null);

        verify(endpointRepository, never()).findByUrlPatternAndHttpMethod(any(), any());
    }

    @Test
    @DisplayName("sync rejects an entry without METHOD:PATH")
    void sync_rejectsInvalidFormat() {
        assertThatThrownBy(() -> permissionEndpointService.sync(module, privilege, "GET /api/v1/employees"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("METHOD:PATH");
    }

    @Test
    @DisplayName("sync rejects an unsupported HTTP method")
    void sync_rejectsUnsupportedMethod() {
        assertThatThrownBy(() -> permissionEndpointService.sync(module, privilege, "TRACE:/api/v1/employees"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported HTTP method");
    }

    @Test
    @DisplayName("sync rejects a path that does not start with '/'")
    void sync_rejectsRelativePath() {
        assertThatThrownBy(() -> permissionEndpointService.sync(module, privilege, "GET:api/v1/employees"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must start with '/'");
    }
}
