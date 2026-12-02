package com.sagar.hr.permission.controller;

import com.sagar.hr.permission.dto.response.ModulePrivilegeMappingResponse;
import com.sagar.hr.permission.dto.response.PermissionResponse;
import com.sagar.hr.permission.service.PermissionService;
import com.sagar.hr.util.enums.Status;
import com.sagar.hr.util.exception.AlreadyInUseException;
import com.sagar.hr.util.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PermissionController.class)
@AutoConfigureMockMvc(addFilters = false)
class PermissionControllerTest {

    private static final String VALID_BODY = """
            {
              "name": "Manage Users",
              "code": "MANAGE_USERS",
              "status": "ACTIVE",
              "modulePrivileges": [
                { "moduleId": 1, "privilegeId": 2, "endpoints": "GET:/api/v1/users" }
              ]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PermissionService permissionService;

    private PermissionResponse permissionResponse(Status status) {
        return PermissionResponse.builder()
                .id(1L)
                .name("Manage Users")
                .code("MANAGE_USERS")
                .status(status)
                .modulePrivileges(List.of(ModulePrivilegeMappingResponse.builder()
                        .moduleId(1L)
                        .moduleName("User")
                        .moduleCode("USER")
                        .privilegeId(2L)
                        .privilegeName("View")
                        .privilegeCode("VIEW")
                        .endpoints("GET:/api/v1/users")
                        .build()))
                .build();
    }

    @Test
    @DisplayName("GET /api/v1/permissions returns status and module-privilege mappings")
    void findAll_returnsStatusAndMappings() throws Exception {
        when(permissionService.findAll()).thenReturn(List.of(permissionResponse(Status.ACTIVE)));

        mockMvc.perform(get("/api/v1/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data[0].code").value("MANAGE_USERS"))
                .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.data[0].modulePrivileges[0].moduleCode").value("USER"))
                .andExpect(jsonPath("$.data[0].modulePrivileges[0].privilegeCode").value("VIEW"))
                .andExpect(jsonPath("$.data[0].modulePrivileges[0].endpoints").value("GET:/api/v1/users"));
    }

    @Test
    @DisplayName("POST /api/v1/permissions creates a permission with its mappings")
    void create_returnsCreated() throws Exception {
        when(permissionService.create(any())).thenReturn(permissionResponse(Status.ACTIVE));

        mockMvc.perform(post("/api/v1/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.httpStatus").value(201))
                .andExpect(jsonPath("$.message").value("Permission created"))
                .andExpect(jsonPath("$.data.modulePrivileges[0].moduleId").value(1))
                .andExpect(jsonPath("$.data.modulePrivileges[0].privilegeId").value(2));

        verify(permissionService).create(any());
    }

    @Test
    @DisplayName("POST /api/v1/permissions rejects a body without modulePrivileges")
    void create_rejectsMissingMappings() throws Exception {
        String body = """
                { "name": "Manage Users", "code": "MANAGE_USERS" }
                """;

        mockMvc.perform(post("/api/v1/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.message", containsString("modulePrivileges")))
                .andExpect(jsonPath("$.message", containsString("at least one module-privilege mapping")));

        verifyNoInteractions(permissionService);
    }

    @Test
    @DisplayName("POST /api/v1/permissions rejects an empty modulePrivileges array")
    void create_rejectsEmptyMappings() throws Exception {
        String body = """
                { "name": "Manage Users", "code": "MANAGE_USERS", "modulePrivileges": [] }
                """;

        mockMvc.perform(post("/api/v1/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("modulePrivileges")));

        verifyNoInteractions(permissionService);
    }

    @Test
    @DisplayName("POST /api/v1/permissions validates the nested module/privilege ids")
    void create_rejectsNullModuleId() throws Exception {
        String body = """
                { "name": "Manage Users", "code": "MANAGE_USERS",
                  "modulePrivileges": [ { "privilegeId": 2 } ] }
                """;

        mockMvc.perform(post("/api/v1/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("modulePrivileges[0].moduleId")));

        verifyNoInteractions(permissionService);
    }

    @Test
    @DisplayName("POST /api/v1/permissions maps a duplicate to 409")
    void create_returnsConflict() throws Exception {
        when(permissionService.create(any()))
                .thenThrow(new AlreadyInUseException("Permission code is already taken: MANAGE_USERS"));

        mockMvc.perform(post("/api/v1/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.httpStatus").value(409))
                .andExpect(jsonPath("$.status").value(false));
    }

    @Test
    @DisplayName("PUT /api/v1/permissions/{id} updates permissions with mappings")
    void update_returnsOk() throws Exception {
        when(permissionService.update(eq(1L), any())).thenReturn(permissionResponse(Status.INACTIVE));

        String body = """
                {
                  "name": "Manage Users",
                  "code": "MANAGE_USERS",
                  "status": "INACTIVE",
                  "modulePrivileges": [ { "moduleId": 1, "privilegeId": 2, "endpoints": "GET:/api/v1/users" } ]
                }
                """;

        mockMvc.perform(put("/api/v1/permissions/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Permission updated"))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"))
                .andExpect(jsonPath("$.data.modulePrivileges[0].moduleId").value(1));

        verify(permissionService).update(eq(1L), any());
    }

    @Test
    @DisplayName("PUT /api/v1/permissions/{id} allows omitting modulePrivileges")
    void update_allowsMissingMappings() throws Exception {
        when(permissionService.update(eq(1L), any())).thenReturn(permissionResponse(Status.ACTIVE));

        String body = """
                { "name": "Manage Users", "code": "MANAGE_USERS" }
                """;

        mockMvc.perform(put("/api/v1/permissions/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.modulePrivileges[0].privilegeCode").value("VIEW"));
    }

    @Test
    @DisplayName("PUT /api/v1/permissions/{id} rejects an explicit empty mapping list")
    void update_rejectsEmptyMappings() throws Exception {
        String body = """
                { "name": "Manage Users", "code": "MANAGE_USERS", "modulePrivileges": [] }
                """;

        mockMvc.perform(put("/api/v1/permissions/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("modulePrivileges")));

        verifyNoInteractions(permissionService);
    }

    @Test
    @DisplayName("PUT /api/v1/permissions/{id} maps an unknown id to 404")
    void update_returnsNotFound() throws Exception {
        when(permissionService.update(eq(99L), any()))
                .thenThrow(new NotFoundException("Permission not found with id: 99"));

        mockMvc.perform(put("/api/v1/permissions/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.httpStatus").value(404));
    }

    @Test
    @DisplayName("DELETE /api/v1/permissions/{id} returns 200 with a readable body")
    void delete_returnsOkWithBody() throws Exception {
        mockMvc.perform(delete("/api/v1/permissions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Permission deleted"))
                .andExpect(jsonPath("$.data").value(nullValue()));

        verify(permissionService).deleteById(1L);
    }

    @Test
    @DisplayName("DELETE /api/v1/permissions/{id} maps an unknown id to 404")
    void delete_returnsNotFound() throws Exception {
        doThrow(new NotFoundException("Permission not found with id: 99"))
                .when(permissionService).deleteById(99L);

        mockMvc.perform(delete("/api/v1/permissions/99"))
                .andExpect(status().isNotFound());
    }
}
