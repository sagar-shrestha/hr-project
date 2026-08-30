package com.sagar.hr.endpoint.dto.request;

import com.sagar.hr.util.enums.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
public class CreateEndpointRequest {

    @NotBlank
    @Size(max = 100)
    private String name;

    @NotBlank
    @Size(max = 20)
    private String code;

    @NotBlank
    @Size(max = 255)
    private String urlPattern;

    @NotBlank
    @Pattern(regexp = "(?i)GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS",
            message = "must be one of GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS")
    private String httpMethod;

    private Status status;

    private List<ModulePrivilegeRequest> modulePrivileges;
}