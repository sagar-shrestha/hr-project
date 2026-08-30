package com.sagar.hr.endpoint.service;

import com.sagar.hr.endpoint.dto.request.CreateEndpointRequest;
import com.sagar.hr.endpoint.dto.request.UpdateEndpointRequest;
import com.sagar.hr.endpoint.dto.response.EndpointResponse;
import com.sagar.hr.endpoint.entity.Endpoint;
import com.sagar.hr.endpoint.entity.ModulesPrivilegesMappingEndpoints;
import com.sagar.hr.endpoint.exception.EndpointNotFoundException;
import com.sagar.hr.endpoint.mapper.EndpointMapper;
import com.sagar.hr.endpoint.repository.EndpointRepository;
import com.sagar.hr.endpoint.repository.ModulesPrivilegesMappingEndpointsRepository;
import com.sagar.hr.modules.repository.ModulesRepository;
import com.sagar.hr.privileges.repository.PrivilegesRepository;
import com.sagar.hr.util.enums.Status;
import com.sagar.hr.util.exception.AlreadyInUseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the save / update / delete business rules of {@link EndpointServiceImpl}.
 * Repository layer is mocked; the mapper is the real one.
 */
@ExtendWith(MockitoExtension.class)
class EndpointServiceImplTest {

    @Mock
    private EndpointRepository endpointRepository;

    @Mock
    private ModulesRepository modulesRepository;

    @Mock
    private PrivilegesRepository privilegesRepository;

    @Mock
    private ModulesPrivilegesMappingEndpointsRepository mappingRepository;

    private EndpointServiceImpl endpointService;

    @BeforeEach
    void setUp() {
        endpointService = new EndpointServiceImpl(
                endpointRepository,
                new EndpointMapper(),
                modulesRepository,
                privilegesRepository,
                mappingRepository);
    }

    private Endpoint existingEndpoint() {
        return Endpoint.builder()
                .id(1L)
                .name("Old name")
                .code("OLD_CODE")
                .urlPattern("/api/v1/old")
                .httpMethod("GET")
                .status(Status.DISABLED)
                .build();
    }

    private UpdateEndpointRequest updateRequest(Status status) {
        return UpdateEndpointRequest.builder()
                .name("New name")
                .code("NEW_CODE")
                .urlPattern("/api/v1/new")
                .httpMethod("post")
                .status(status)
                .build();
    }

    private void stubUniqueChecks(String name, String code, String urlPattern, String httpMethod,
                                  Endpoint clash) {
        when(endpointRepository.findByName(name)).thenReturn(Optional.empty());
        when(endpointRepository.findByCode(code)).thenReturn(Optional.empty());
        when(endpointRepository.findByUrlPatternAndHttpMethod(urlPattern, httpMethod))
                .thenReturn(clash == null ? Optional.empty() : Optional.of(clash));
    }

    // ---------------------------------------------------------------- create

    @Test
    @DisplayName("create rejects a path+method pair that already exists")
    void create_throwsConflictWhenPathAndMethodAlreadyRegistered() {
        stubUniqueChecks("New name", "NEW_CODE", "/api/v1/new", "POST", existingEndpoint());

        CreateEndpointRequest request = CreateEndpointRequest.builder()
                .name("New name")
                .code("NEW_CODE")
                .urlPattern("/api/v1/new")
                .httpMethod("post")
                .build();

        assertThatThrownBy(() -> endpointService.create(request))
                .isInstanceOf(AlreadyInUseException.class)
                .hasMessageContaining("POST /api/v1/new");

        verify(endpointRepository, never()).save(any());
    }

    @Test
    @DisplayName("create allows the same path with a different HTTP method")
    void create_allowsSamePathWithDifferentHttpMethod() {
        stubUniqueChecks("New name", "NEW_CODE", "/api/v1/new", "POST", null);
        when(endpointRepository.save(any(Endpoint.class))).thenAnswer(invocation -> {
            Endpoint toSave = invocation.getArgument(0);
            toSave.setId(10L);
            return toSave;
        });

        CreateEndpointRequest request = CreateEndpointRequest.builder()
                .name("New name")
                .code("NEW_CODE")
                .urlPattern("/api/v1/new")
                .httpMethod("post")
                .build();

        EndpointResponse response = endpointService.create(request);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getHttpMethod()).isEqualTo("POST");
        assertThat(response.getStatus()).isEqualTo(Status.ACTIVE);
    }

    @Test
    @DisplayName("create normalizes the HTTP method to upper case before validating uniqueness")
    void create_normalizesHttpMethod() {
        stubUniqueChecks("New name", "NEW_CODE", "/api/v1/new", "DELETE", null);
        when(endpointRepository.save(any(Endpoint.class))).thenAnswer(invocation -> {
            Endpoint toSave = invocation.getArgument(0);
            toSave.setId(11L);
            return toSave;
        });

        endpointService.create(CreateEndpointRequest.builder()
                .name("New name")
                .code("NEW_CODE")
                .urlPattern("/api/v1/new")
                .httpMethod("delete")
                .build());

        verify(endpointRepository).findByUrlPatternAndHttpMethod("/api/v1/new", "DELETE");
    }

    // ---------------------------------------------------------------- update

    @Test
    @DisplayName("update keeps the current status when the request omits it")
    void update_keepsCurrentStatusWhenRequestStatusIsNull() {
        Endpoint endpoint = existingEndpoint();
        when(endpointRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(endpoint));
        stubUniqueChecks("New name", "NEW_CODE", "/api/v1/new", "POST", null);
        when(endpointRepository.save(endpoint)).thenReturn(endpoint);

        endpointService.update(1L, updateRequest(null));

        assertThat(endpoint.getStatus()).isEqualTo(Status.DISABLED);
        assertThat(endpoint.getHttpMethod()).isEqualTo("POST");
        assertThat(endpoint.getUrlPattern()).isEqualTo("/api/v1/new");
    }

    @Test
    @DisplayName("update applies the requested status when one is provided")
    void update_appliesProvidedStatus() {
        Endpoint endpoint = existingEndpoint();
        when(endpointRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(endpoint));
        stubUniqueChecks("New name", "NEW_CODE", "/api/v1/new", "POST", null);
        when(endpointRepository.save(endpoint)).thenReturn(endpoint);

        endpointService.update(1L, updateRequest(Status.INACTIVE));

        assertThat(endpoint.getStatus()).isEqualTo(Status.INACTIVE);
    }

    @Test
    @DisplayName("update treats its own record as a non-clash when uniqueness is checked")
    void update_ignoresItselfDuringUniquenessCheck() {
        Endpoint endpoint = existingEndpoint();
        when(endpointRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(endpoint));
        when(endpointRepository.findByName("New name")).thenReturn(Optional.of(endpoint));
        when(endpointRepository.findByCode("NEW_CODE")).thenReturn(Optional.empty());
        when(endpointRepository.findByUrlPatternAndHttpMethod("/api/v1/new", "POST"))
                .thenReturn(Optional.empty());
        when(endpointRepository.save(endpoint)).thenReturn(endpoint);

        endpointService.update(1L, updateRequest(null));

        assertThat(endpoint.getName()).isEqualTo("New name");
    }

    @Test
    @DisplayName("update rejects a soft-deleted endpoint with EndpointNotFoundException")
    void update_throwsNotFoundWhenEndpointIsGone() {
        when(endpointRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> endpointService.update(99L, updateRequest(null)))
                .isInstanceOf(EndpointNotFoundException.class)
                .hasMessageContaining("99");

        verify(endpointRepository, never()).save(any());
    }

    // ---------------------------------------------------------------- delete

    @Test
    @DisplayName("delete soft-deletes the endpoint and deactivates its module-privilege mappings")
    void delete_softDeletesEndpointAndMappings() {
        ModulesPrivilegesMappingEndpoints mapping = ModulesPrivilegesMappingEndpoints.builder().build();
        Endpoint endpoint = existingEndpoint();
        endpoint.setMappings(new HashSet<>(Set.of(mapping)));

        when(endpointRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(endpoint));
        when(endpointRepository.save(endpoint)).thenReturn(endpoint);

        endpointService.deleteById(1L);

        assertThat(endpoint.getStatus()).isEqualTo(Status.INACTIVE);
        assertThat(endpoint.getActive()).isFalse();
        assertThat(mapping.getActive()).isFalse();
        verify(endpointRepository).save(endpoint);
        verify(endpointRepository, never()).deleteById(1L);
    }

    @Test
    @DisplayName("delete of an unknown id throws EndpointNotFoundException and saves nothing")
    void delete_throwsNotFoundWhenEndpointIsGone() {
        when(endpointRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> endpointService.deleteById(99L))
                .isInstanceOf(EndpointNotFoundException.class)
                .hasMessageContaining("99");

        verify(endpointRepository, never()).save(any());
        verifyNoInteractions(mappingRepository);
    }
}
