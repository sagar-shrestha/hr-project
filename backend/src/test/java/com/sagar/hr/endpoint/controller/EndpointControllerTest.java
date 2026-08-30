package com.sagar.hr.endpoint.controller;

import com.sagar.hr.endpoint.dto.response.EndpointResponse;
import com.sagar.hr.endpoint.exception.EndpointNotFoundException;
import com.sagar.hr.endpoint.service.EndpointService;
import com.sagar.hr.util.enums.Status;
import com.sagar.hr.util.exception.AlreadyInUseException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller slice tests for {@link EndpointController} save, update and delete endpoints.
 * Service layer is mocked; these tests guard the HTTP contract (status codes, GlobalApiResponse
 * envelope, request validation and exception mapping).
 */
@WebMvcTest(EndpointController.class)
@AutoConfigureMockMvc(addFilters = false)
class EndpointControllerTest {

    private static final String VALID_BODY = """
            {
              "name": "List endpoints",
              "code": "ENDPOINT_LIST",
              "urlPattern": "/api/v1/endpoints",
              "httpMethod": "GET",
              "status": "ACTIVE"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EndpointService endpointService;

    private EndpointResponse endpointResponse() {
        return EndpointResponse.builder()
                .id(1L)
                .name("List endpoints")
                .code("ENDPOINT_LIST")
                .urlPattern("/api/v1/endpoints")
                .httpMethod("GET")
                .status(Status.ACTIVE)
                .build();
    }

    // ---------------------------------------------------------------- save

    @Test
    @DisplayName("POST /api/v1/endpoints returns 201 with the created endpoint wrapped in GlobalApiResponse")
    void saveEndpoint_returnsCreated() throws Exception {
        when(endpointService.create(any())).thenReturn(endpointResponse());

        mockMvc.perform(post("/api/v1/endpoints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.httpStatus").value(201))
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.message").value("Endpoint saved"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.code").value("ENDPOINT_LIST"))
                .andExpect(jsonPath("$.data.modulePrivileges").isArray());

        verify(endpointService).create(any());
    }

    @Test
    @DisplayName("POST /api/v1/endpoints rejects a blank name with 400 and never calls the service")
    void saveEndpoint_rejectsBlankName() throws Exception {
        String body = VALID_BODY.replace("\"List endpoints\"", "\"  \"");

        mockMvc.perform(post("/api/v1/endpoints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.httpStatus").value(400))
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.message", containsString("name")));

        verifyNoInteractions(endpointService);
    }

    @Test
    @DisplayName("POST /api/v1/endpoints rejects an unsupported HTTP method with 400")
    void saveEndpoint_rejectsInvalidHttpMethod() throws Exception {
        String body = VALID_BODY.replace("\"GET\"", "\"TRACE\"");

        mockMvc.perform(post("/api/v1/endpoints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.message", containsString("httpMethod")));

        verifyNoInteractions(endpointService);
    }

    @Test
    @DisplayName("POST /api/v1/endpoints rejects a name longer than the DB column with 400")
    void saveEndpoint_rejectsOversizedName() throws Exception {
        String longName = "x".repeat(101);
        String body = VALID_BODY.replace("\"List endpoints\"", "\"" + longName + "\"");

        mockMvc.perform(post("/api/v1/endpoints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("name")));

        verifyNoInteractions(endpointService);
    }

    @Test
    @DisplayName("POST /api/v1/endpoints rejects a missing httpMethod with 400")
    void saveEndpoint_rejectsMissingHttpMethod() throws Exception {
        String body = VALID_BODY.replace("\"httpMethod\": \"GET\",", "");

        mockMvc.perform(post("/api/v1/endpoints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("httpMethod")));

        verifyNoInteractions(endpointService);
    }

    @Test
    @DisplayName("POST /api/v1/endpoints maps a duplicate endpoint to 409")
    void saveEndpoint_returnsConflictOnDuplicate() throws Exception {
        when(endpointService.create(any()))
                .thenThrow(new AlreadyInUseException("Endpoint GET /api/v1/endpoints is already taken"));

        mockMvc.perform(post("/api/v1/endpoints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.httpStatus").value(409))
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.message", containsString("already taken")));
    }

    // -------------------------------------------------------------- update

    @Test
    @DisplayName("PUT /api/v1/endpoints/{id} returns 200 with the updated endpoint")
    void update_returnsOk() throws Exception {
        EndpointResponse updated = EndpointResponse.builder()
                .id(1L)
                .name("List endpoints v2")
                .code("ENDPOINT_LIST")
                .urlPattern("/api/v1/endpoints")
                .httpMethod("GET")
                .status(Status.INACTIVE)
                .build();
        when(endpointService.update(eq(1L), any())).thenReturn(updated);

        String body = """
                {
                  "name": "List endpoints v2",
                  "code": "ENDPOINT_LIST",
                  "urlPattern": "/api/v1/endpoints",
                  "httpMethod": "get",
                  "status": "INACTIVE"
                }
                """;

        mockMvc.perform(put("/api/v1/endpoints/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.httpStatus").value(200))
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.message").value("Endpoint updated"))
                .andExpect(jsonPath("$.data.name").value("List endpoints v2"))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        verify(endpointService).update(eq(1L), any());
    }

    @Test
    @DisplayName("PUT /api/v1/endpoints/{id} rejects an invalid HTTP method with 400")
    void update_rejectsInvalidHttpMethod() throws Exception {
        String body = VALID_BODY.replace("\"GET\"", "\"CONNECT\"");

        mockMvc.perform(put("/api/v1/endpoints/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.message", containsString("httpMethod")));

        verify(endpointService, never()).update(any(), any());
    }

    @Test
    @DisplayName("PUT /api/v1/endpoints/{id} maps a missing endpoint to 404")
    void update_returnsNotFound() throws Exception {
        when(endpointService.update(eq(99L), any()))
                .thenThrow(new EndpointNotFoundException("Endpoint not found with id: 99"));

        mockMvc.perform(put("/api/v1/endpoints/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.httpStatus").value(404))
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.message", containsString("99")));
    }

    @Test
    @DisplayName("PUT /api/v1/endpoints/{id} maps a name/code/path clash to 409")
    void update_returnsConflict() throws Exception {
        when(endpointService.update(eq(1L), any()))
                .thenThrow(new AlreadyInUseException("Endpoint name is already taken: List endpoints"));

        mockMvc.perform(put("/api/v1/endpoints/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.httpStatus").value(409))
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.message", containsString("already taken")));
    }

    // -------------------------------------------------------------- delete

    @Test
    @DisplayName("DELETE /api/v1/endpoints/{id} returns 200 with a readable GlobalApiResponse body")
    void delete_returnsOkWithBody() throws Exception {
        mockMvc.perform(delete("/api/v1/endpoints/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.httpStatus").value(200))
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.message").value("Endpoint deleted"))
                .andExpect(jsonPath("$.data").value(nullValue()));

        verify(endpointService).deleteById(1L);
    }

    @Test
    @DisplayName("DELETE /api/v1/endpoints/{id} must not answer 204, so clients can read the JSON envelope")
    void delete_doesNotReturnNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/endpoints/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true));
    }

    @Test
    @DisplayName("DELETE /api/v1/endpoints/{id} maps a missing or already deleted endpoint to 404")
    void delete_returnsNotFound() throws Exception {
        org.mockito.Mockito.doThrow(new EndpointNotFoundException("Endpoint not found with id: 99"))
                .when(endpointService).deleteById(99L);

        mockMvc.perform(delete("/api/v1/endpoints/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.httpStatus").value(404))
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.message", containsString("99")));
    }
}
