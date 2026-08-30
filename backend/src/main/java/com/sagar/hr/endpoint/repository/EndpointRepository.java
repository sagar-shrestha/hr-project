package com.sagar.hr.endpoint.repository;

import com.sagar.hr.endpoint.entity.Endpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EndpointRepository extends JpaRepository<Endpoint, Long> {

    Optional<Endpoint> findByName(String name);

    Optional<Endpoint> findByCode(String code);

    Optional<Endpoint> findByUrlPatternAndHttpMethod(String urlPattern, String httpMethod);

    List<Endpoint> findAllByActiveTrue();

    Optional<Endpoint> findByIdAndActiveTrue(Long id);
}
