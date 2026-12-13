package com.careerpulse.auth.repository;

import com.careerpulse.auth.entity.TokenType;
import com.careerpulse.auth.entity.VerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {
    Optional<VerificationToken> findByTokenAndTokenType(String token, TokenType tokenType);
}
