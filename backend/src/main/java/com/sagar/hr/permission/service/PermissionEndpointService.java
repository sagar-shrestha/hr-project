package com.sagar.hr.permission.service;

import com.sagar.hr.endpoint.entity.Endpoint;
import com.sagar.hr.endpoint.entity.ModulesPrivilegesMappingEndpoints;
import com.sagar.hr.endpoint.repository.EndpointRepository;
import com.sagar.hr.endpoint.repository.ModulesPrivilegesMappingEndpointsRepository;
import com.sagar.hr.modules.entity.Modules;
import com.sagar.hr.privileges.entity.Privileges;
import com.sagar.hr.util.enums.Status;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

/**
 * Turns the {@code endpoints} text of a permission mapping ("GET:/api/v1/users,POST:/api/v1/users")
 * into endpoint records and links them to the module+privilege pair.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionEndpointService {

    private static final Set<String> ALLOWED_METHODS =
            Set.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");

    private static final int ENDPOINT_CODE_MAX_LENGTH = 20;
    private static final int ENDPOINT_NAME_MAX_LENGTH = 100;

    private final EndpointRepository endpointRepository;
    private final ModulesPrivilegesMappingEndpointsRepository pairEndpointRepository;

    @Transactional
    public void sync(Modules module, Privileges privilege, String endpoints) {
        if (endpoints == null || endpoints.isBlank()) {
            return;
        }
        for (String raw : endpoints.split(",")) {
            String entry = raw.trim();
            if (entry.isEmpty()) {
                continue;
            }
            String[] parts = entry.split(":", 2);
            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid endpoint '" + entry + "', expected METHOD:PATH");
            }
            String method = parts[0].trim().toUpperCase(Locale.ROOT);
            String path = parts[1].trim();
            if (!ALLOWED_METHODS.contains(method)) {
                throw new IllegalArgumentException("Unsupported HTTP method: " + method);
            }
            if (!path.startsWith("/")) {
                throw new IllegalArgumentException("Endpoint path must start with '/': " + path);
            }

            Endpoint endpoint = endpointRepository.findByUrlPatternAndHttpMethod(path, method)
                    .orElseGet(() -> endpointRepository.save(Endpoint.builder()
                            .name(truncate(module.getName() + " " + privilege.getName() + " " + method,
                                    ENDPOINT_NAME_MAX_LENGTH))
                            .code(uniqueCode(module.getCode(), privilege.getCode(), method))
                            .urlPattern(path)
                            .httpMethod(method)
                            .status(Status.ACTIVE)
                            .build()));

            if (!pairEndpointRepository.existsByModulesIdAndPrivilegesIdAndEndpointId(
                    module.getId(), privilege.getId(), endpoint.getId())) {
                pairEndpointRepository.save(ModulesPrivilegesMappingEndpoints.builder()
                        .modules(module)
                        .privileges(privilege)
                        .endpoint(endpoint)
                        .build());
            }
            log.info("Endpoint {} {} linked to pair {}/{}", method, path, module.getCode(), privilege.getCode());
        }
    }

    private String uniqueCode(String moduleCode, String privilegeCode, String method) {
        String base = truncate((moduleCode + "_" + privilegeCode + "_" + method)
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9_]", "_"), ENDPOINT_CODE_MAX_LENGTH);
        String candidate = base;
        int suffix = 1;
        while (endpointRepository.findByCode(candidate).isPresent()) {
            suffix++;
            String tail = "_" + suffix;
            candidate = truncate(base, ENDPOINT_CODE_MAX_LENGTH - tail.length()) + tail;
        }
        return candidate;
    }

    private String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
