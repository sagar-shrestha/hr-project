package com.sagar.hr.permission.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ModulePrivilegeMappingRequest {

    @NotNull
    private Long moduleId;

    @NotNull
    private Long privilegeId;

    /**
     * Comma-separated endpoints for the pair, e.g. {@code GET:/api/v1/users,POST:/api/v1/users}.
     */
    @Size(max = 1000)
    private String endpoints;
}
