package com.sagar.hr.permission.dto.request;

import com.sagar.hr.util.enums.Status;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
public class UpdatePermissionRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String code;

    private Status status;

    /**
     * Omitted ({@code null}) keeps the current mappings; an empty list is rejected.
     */
    @Size(min = 1, message = "modulePrivileges cannot be empty when provided")
    @Valid
    private List<ModulePrivilegeMappingRequest> modulePrivileges;
}
