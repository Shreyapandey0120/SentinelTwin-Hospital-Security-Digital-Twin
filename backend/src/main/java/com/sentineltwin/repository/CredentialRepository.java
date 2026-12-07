package com.sentineltwin.repository;

import com.sentineltwin.entity.Credential;
import com.sentineltwin.entity.Visit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CredentialRepository extends JpaRepository<Credential, Long> {
    Optional<Credential> findByToken(String token);

    Optional<Credential> findByVisit(Visit visit);
}
