package com.sagar.hr.permission.dto.response;

import com.sagar.hr.util.enums.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PermissionResponse {

    private Long id;
    private String name;
    private String code;
    private Status status;

    @Builder.Default
    private List<ModulePrivilegeMappingResponse> modulePrivileges = List.of();
}
