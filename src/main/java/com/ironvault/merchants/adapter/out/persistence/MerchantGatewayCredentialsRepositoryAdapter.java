package com.ironvault.merchants.adapter.out.persistence;

import com.ironvault.merchants.adapter.out.entity.MerchantGatewayCredentialsEntity;
import com.ironvault.merchants.domain.model.MerchantGatewayCredentials;
import com.ironvault.merchants.domain.port.out.MerchantGatewayCredentialsRepositoryPort;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class MerchantGatewayCredentialsRepositoryAdapter implements MerchantGatewayCredentialsRepositoryPort {

    private final MerchantGatewayCredentialsJpaRepository jpaRepository;
    private final TokenCipher tokenCipher;

    public MerchantGatewayCredentialsRepositoryAdapter(MerchantGatewayCredentialsJpaRepository jpaRepository,
                                                       TokenCipher tokenCipher) {
        this.jpaRepository = jpaRepository;
        this.tokenCipher = tokenCipher;
    }

    @Override
    public MerchantGatewayCredentials save(MerchantGatewayCredentials credentials) {
        MerchantGatewayCredentialsEntity entity = toEntity(credentials);
        MerchantGatewayCredentialsEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<MerchantGatewayCredentials> findByMerchantId(UUID merchantId) {
        return jpaRepository.findByMerchantId(merchantId)
                .map(this::toDomain);
    }

    @Override
    public List<MerchantGatewayCredentials> findExpiringBefore(LocalDateTime limit) {
        return jpaRepository.findByRefreshTokenIsNotNullAndExpiresAtBefore(limit)
                .stream()
                .map(this::toDomain)
                .toList();
    }


    private MerchantGatewayCredentialsEntity toEntity(MerchantGatewayCredentials domain) {
        return new MerchantGatewayCredentialsEntity(
                domain.getId(),
                domain.getMerchantId(),
                tokenCipher.encrypt(domain.getAccessToken(), domain.getMerchantId()),
                tokenCipher.encrypt(domain.getRefreshToken(), domain.getMerchantId()),
                domain.getMpUserId(),
                domain.getExpiresAt(),
                domain.getConnectedAt(),
                domain.getUpdatedAt()
        );
    }

    private MerchantGatewayCredentials toDomain(MerchantGatewayCredentialsEntity entity) {
        return new MerchantGatewayCredentials(
                entity.getId(),
                entity.getMerchantId(),
                tokenCipher.decrypt(entity.getAccessToken(), entity.getMerchantId()),
                tokenCipher.decrypt(entity.getRefreshToken(), entity.getMerchantId()),
                entity.getMpUserId(),
                entity.getExpiresAt(),
                entity.getConnectedAt(),
                entity.getUpdatedAt()
        );
    }
}
