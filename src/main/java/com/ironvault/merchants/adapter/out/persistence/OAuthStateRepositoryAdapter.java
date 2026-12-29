package com.ironvault.merchants.adapter.out.persistence;

import com.ironvault.merchants.adapter.out.entity.OAuthStateEntity;
import com.ironvault.merchants.domain.port.out.OAuthStateRepositoryPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Component
public class OAuthStateRepositoryAdapter implements OAuthStateRepositoryPort {

    private final OAuthStateJpaRepository jpaRepository;

    public OAuthStateRepositoryAdapter(OAuthStateJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional
    public void save(String state, UUID merchantId, LocalDateTime expiresAt) {
        jpaRepository.deleteExpired(LocalDateTime.now());
        jpaRepository.save(new OAuthStateEntity(state, merchantId, expiresAt));
    }

    @Override
    @Transactional
    public Optional<UUID> consume(String state, LocalDateTime now) {
        return jpaRepository.findById(state)
                // Em dois acessos simultâneos, só um consegue apagar: é o que garante o uso único
                .filter(entity -> jpaRepository.deleteByState(state) == 1)
                .filter(entity -> entity.getExpiresAt().isAfter(now))
                .map(OAuthStateEntity::getMerchantId);
    }
}
