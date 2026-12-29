package com.ironvault.merchants.application;

import com.ironvault.merchants.domain.port.in.OAuthStateUseCase;
import com.ironvault.merchants.domain.port.out.OAuthStateRepositoryPort;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;

@Service
public class OAuthStateService implements OAuthStateUseCase {

    private static final int VALIDITY_MINUTES = 10;

    private final SecureRandom random = new SecureRandom();
    private final OAuthStateRepositoryPort repositoryPort;

    public OAuthStateService(OAuthStateRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    @Override
    public String create(UUID merchantId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        repositoryPort.save(state, merchantId, LocalDateTime.now().plusMinutes(VALIDITY_MINUTES));
        return state;
    }

    @Override
    public UUID consume(String state) {
        return repositoryPort.consume(state, LocalDateTime.now())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired state"));
    }
}
