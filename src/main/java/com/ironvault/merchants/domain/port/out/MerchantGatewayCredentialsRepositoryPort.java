package com.ironvault.merchants.domain.port.out;

import com.ironvault.merchants.adapter.out.entity.MerchantGatewayCredentialsEntity;
import com.ironvault.merchants.domain.model.MerchantGatewayCredentials;

import java.util.Optional;
import java.util.UUID;
import java.time.LocalDateTime;
import java.util.List;

public interface MerchantGatewayCredentialsRepositoryPort {

    MerchantGatewayCredentials save(MerchantGatewayCredentials credentials);
    Optional<MerchantGatewayCredentials> findByMerchantId(UUID merchantId);
    List<MerchantGatewayCredentials> findExpiringBefore(LocalDateTime time);
}
