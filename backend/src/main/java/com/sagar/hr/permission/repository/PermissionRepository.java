package com.sagar.hr.permission.repository;

import com.sagar.hr.security.model.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long> {
    Optional<Permission> findByName(String name);

    Optional<Permission> findByCode(String code);

    @Modifying
    @Query(value = "UPDATE permissions SET status = 'INACTIVE', active = false WHERE id = :id", nativeQuery = true)
    void deletePermissionsById(@Param("id") long id);
}
