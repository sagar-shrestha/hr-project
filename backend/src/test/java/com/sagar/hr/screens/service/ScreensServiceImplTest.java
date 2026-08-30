package com.sagar.hr.screens.service;

import com.sagar.hr.modules.entity.Modules;
import com.sagar.hr.modules.mapper.ModulesMapper;
import com.sagar.hr.modules.repository.ModulesRepository;
import com.sagar.hr.privileges.mapper.PrivilegesMapper;
import com.sagar.hr.screens.dto.request.CreateScreensRequest;
import com.sagar.hr.screens.dto.request.ModuleRequest;
import com.sagar.hr.screens.dto.request.UpdateScreensRequest;
import com.sagar.hr.screens.dto.response.ScreensResponse;
import com.sagar.hr.screens.entity.Screens;
import com.sagar.hr.screens.mapper.ScreensMapper;
import com.sagar.hr.screens.repository.ScreensRepository;
import com.sagar.hr.util.enums.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Business-rule tests for {@link ScreensServiceImpl}: a screen may not be
 * created (or left) without at least one module.
 */
@ExtendWith(MockitoExtension.class)
class ScreensServiceImplTest {

    @Mock
    private ScreensRepository screensRepository;

    @Mock
    private ModulesRepository modulesRepository;

    private ScreensServiceImpl screensService;

    @BeforeEach
    void setUp() {
        ScreensMapper screensMapper = new ScreensMapper(
                new ModulesMapper(new PrivilegesMapper()));
        screensService = new ScreensServiceImpl(screensRepository, screensMapper, modulesRepository);
    }

    private CreateScreensRequest createRequest(List<ModuleRequest> modules) {
        return CreateScreensRequest.builder()
                .name("Dashboard")
                .code("DASH")
                .status(Status.ACTIVE)
                .modules(modules)
                .build();
    }

    private UpdateScreensRequest updateRequest(List<ModuleRequest> modules) {
        return UpdateScreensRequest.builder()
                .name("Dashboard")
                .code("DASH")
                .status(Status.ACTIVE)
                .modules(modules)
                .build();
    }

    private ModuleRequest moduleRequest(String name, String code) {
        return ModuleRequest.builder().name(name).code(code).build();
    }

    private Screens existingScreen() {
        Screens screen = Screens.builder()
                .id(1L)
                .name("Dashboard")
                .code("DASH")
                .status(Status.ACTIVE)
                .build();
        screen.setModules(new ArrayList<>(List.of(
                Modules.builder().id(10L).name("Employee").code("EMP").status(Status.ACTIVE).build())));
        return screen;
    }

    // ---------------------------------------------------------------- create

    @Test
    @DisplayName("create rejects a screen without modules and never saves it")
    void create_throwsWhenModulesAreMissing() {
        assertThatThrownBy(() -> screensService.create(createRequest(null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one module");

        verify(screensRepository, never()).save(any());
    }

    @Test
    @DisplayName("create rejects a screen with an empty module list")
    void create_throwsWhenModulesAreEmpty() {
        assertThatThrownBy(() -> screensService.create(createRequest(List.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one module");

        verify(screensRepository, never()).save(any());
    }

    @Test
    @DisplayName("create saves the screen when at least one module is supplied")
    void create_savesScreenWithModules() {
        when(screensRepository.findByName("Dashboard")).thenReturn(Optional.empty());
        when(screensRepository.findByCode("DASH")).thenReturn(Optional.empty());
        when(modulesRepository.findByName("Employee")).thenReturn(Optional.empty());
        when(modulesRepository.findByCode("EMP")).thenReturn(Optional.empty());
        when(screensRepository.save(any(Screens.class))).thenAnswer(invocation -> {
            Screens toSave = invocation.getArgument(0);
            toSave.setId(5L);
            return toSave;
        });

        ScreensResponse response = screensService.create(
                createRequest(List.of(moduleRequest("Employee", "EMP"))));

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getModules()).hasSize(1);
        assertThat(response.getModules().get(0).getName()).isEqualTo("Employee");
    }

    // ---------------------------------------------------------------- update

    @Test
    @DisplayName("update without modules keeps the existing mappings")
    void update_withNullModulesKeepsExisting() {
        Screens screen = existingScreen();
        when(screensRepository.findById(1L)).thenReturn(Optional.of(screen));
        when(screensRepository.findByName("Dashboard")).thenReturn(Optional.empty());
        when(screensRepository.findByCode("DASH")).thenReturn(Optional.empty());
        when(screensRepository.save(screen)).thenReturn(screen);

        ScreensResponse response = screensService.update(1L, updateRequest(null));

        assertThat(response.getModules()).hasSize(1);
        assertThat(response.getModules().get(0).getCode()).isEqualTo("EMP");
    }

    @Test
    @DisplayName("update with an empty module list is rejected and saves nothing")
    void update_withEmptyModulesIsRejected() {
        Screens screen = existingScreen();
        when(screensRepository.findById(1L)).thenReturn(Optional.of(screen));
        when(screensRepository.findByName("Dashboard")).thenReturn(Optional.empty());
        when(screensRepository.findByCode("DASH")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> screensService.update(1L, updateRequest(List.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one module");

        verify(screensRepository, never()).save(any());
    }

    @Test
    @DisplayName("update with modules replaces the existing mappings")
    void update_withModulesReplacesExisting() {
        Screens screen = existingScreen();
        when(screensRepository.findById(1L)).thenReturn(Optional.of(screen));
        when(screensRepository.findByName("Dashboard")).thenReturn(Optional.empty());
        when(screensRepository.findByCode("DASH")).thenReturn(Optional.empty());
        when(modulesRepository.findByName("Payroll")).thenReturn(Optional.empty());
        when(modulesRepository.findByCode("PAY")).thenReturn(Optional.empty());
        when(screensRepository.save(screen)).thenReturn(screen);

        ScreensResponse response = screensService.update(
                1L, updateRequest(List.of(moduleRequest("Payroll", "PAY"))));

        assertThat(response.getModules()).hasSize(1);
        assertThat(response.getModules().get(0).getName()).isEqualTo("Payroll");
    }
}
