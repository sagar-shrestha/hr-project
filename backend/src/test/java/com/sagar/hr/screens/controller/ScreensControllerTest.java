package com.sagar.hr.screens.controller;

import com.sagar.hr.modules.dto.response.ModulesResponse;
import com.sagar.hr.screens.dto.response.ScreensResponse;
import com.sagar.hr.screens.service.ScreensService;
import com.sagar.hr.util.enums.Status;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller slice tests for the "a screen needs at least one module" rule.
 */
@WebMvcTest(ScreensController.class)
@AutoConfigureMockMvc(addFilters = false)
class ScreensControllerTest {

    private static final String VALID_BODY = """
            {
              "name": "Dashboard",
              "code": "DASH",
              "status": "ACTIVE",
              "modules": [
                { "name": "Employee", "code": "EMP" }
              ]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ScreensService screensService;

    private ScreensResponse screenResponse() {
        return ScreensResponse.builder()
                .id(1L)
                .name("Dashboard")
                .code("DASH")
                .status(Status.ACTIVE)
                .modules(List.of(ModulesResponse.builder()
                        .id(10L)
                        .name("Employee")
                        .code("EMP")
                        .status(Status.ACTIVE)
                        .build()))
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/screens creates the screen when a module is supplied")
    void create_returnsCreated() throws Exception {
        when(screensService.create(any())).thenReturn(screenResponse());

        mockMvc.perform(post("/api/v1/screens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.httpStatus").value(201))
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.name").value("Dashboard"))
                .andExpect(jsonPath("$.data.modules[0].name").value("Employee"));

        verify(screensService).create(any());
    }

    @Test
    @DisplayName("POST /api/v1/screens rejects a body without modules")
    void create_rejectsMissingModules() throws Exception {
        String body = """
                { "name": "DELETE", "code": "DELETE", "status": "ACTIVE" }
                """;

        mockMvc.perform(post("/api/v1/screens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.message", containsString("modules")))
                .andExpect(jsonPath("$.message", containsString("at least one module")));

        verifyNoInteractions(screensService);
    }

    @Test
    @DisplayName("POST /api/v1/screens rejects an empty modules array")
    void create_rejectsEmptyModules() throws Exception {
        String body = """
                { "name": "DELETE", "code": "DELETE", "status": "ACTIVE", "modules": [] }
                """;

        mockMvc.perform(post("/api/v1/screens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("at least one module")));

        verifyNoInteractions(screensService);
    }

    @Test
    @DisplayName("POST /api/v1/screens validates the nested module fields")
    void create_rejectsBlankModuleName() throws Exception {
        String body = """
                { "name": "Dashboard", "code": "DASH", "modules": [ { "name": "  ", "code": "EMP" } ] }
                """;

        mockMvc.perform(post("/api/v1/screens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("modules[0].name")));

        verifyNoInteractions(screensService);
    }

    @Test
    @DisplayName("PUT /api/v1/screens/{id} rejects an explicit empty modules array")
    void update_rejectsEmptyModules() throws Exception {
        String body = """
                { "name": "Dashboard", "code": "DASH", "modules": [] }
                """;

        mockMvc.perform(put("/api/v1/screens/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("modules")));

        verifyNoInteractions(screensService);
    }

    @Test
    @DisplayName("PUT /api/v1/screens/{id} allows omitting modules (mappings stay unchanged)")
    void update_allowsNullModules() throws Exception {
        when(screensService.update(eq(1L), any())).thenReturn(screenResponse());

        String body = """
                { "name": "Dashboard", "code": "DASH", "status": "ACTIVE" }
                """;

        mockMvc.perform(put("/api/v1/screens/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.modules[0].name").value("Employee"));

        verify(screensService).update(eq(1L), any());
    }
}
