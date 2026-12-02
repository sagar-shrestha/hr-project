package com.sagar.hr.permission.mapper;

import com.sagar.hr.permission.dto.response.ModulePrivilegeMappingResponse;
import com.sagar.hr.permission.dto.response.PermissionResponse;
import com.sagar.hr.security.model.Permission;
import org.springframework.stereotype.Component;

@Component
public class PermissionMapper {

    public PermissionResponse toResponse(Permission entity) {
        return PermissionResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .code(entity.getCode())
                .status(entity.getStatus())
                .modulePrivileges(entity.getModulePrivileges().stream()
                        .map(mapping -> ModulePrivilegeMappingResponse.builder()
                                .moduleId(mapping.getModules().getId())
                                .moduleName(mapping.getModules().getName())
                                .moduleCode(mapping.getModules().getCode())
                                .privilegeId(mapping.getPrivileges().getId())
                                .privilegeName(mapping.getPrivileges().getName())
                                .privilegeCode(mapping.getPrivileges().getCode())
                                .endpoints(mapping.getEndpoints())
                                .build())
                        .toList())
                .build();
    }
}
