package com.sagar.hr.permission.entity;

import com.sagar.hr.modules.entity.Modules;
import com.sagar.hr.privileges.entity.Privileges;
import com.sagar.hr.security.model.Permission;
import com.sagar.hr.util.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "modules_privileges_mapping_permission_mapping")
@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Audited
public class ModulesPrivilegesMappingPermission extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "permission_id", nullable = false)
    @ToString.Exclude
    private Permission permission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id", nullable = false)
    private Modules modules;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "privilege_id", nullable = false)
    private Privileges privileges;

    /**
     * Comma-separated endpoints for this module+privilege pair,
     * e.g. {@code GET:/api/v1/users,POST:/api/v1/users}.
     */
    @Column(name = "endpoints", length = 1000)
    private String endpoints;
}
