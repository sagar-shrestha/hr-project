package com.sagar.hr.permission.dto.request;

import com.sagar.hr.util.enums.Status;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class CreatePermissionRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String code;

    private Status status;

    @NotEmpty(message = "at least one module-privilege mapping is required")
    @Valid
    private List<ModulePrivilegeMappingRequest> modulePrivileges;
}
