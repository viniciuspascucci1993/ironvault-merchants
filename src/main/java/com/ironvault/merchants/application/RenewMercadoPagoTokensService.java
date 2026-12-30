package com.ironvault.merchants.application;

import com.ironvault.merchants.domain.model.MerchantGatewayCredentials;
import com.ironvault.merchants.domain.port.out.MercadoPagoOAuthPort;
import com.ironvault.merchants.domain.port.out.MerchantGatewayCredentialsRepositoryPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class RenewMercadoPagoTokensService {

    private static final int DAYS_BEFORE_EXPIRATION = 30;

    private final MercadoPagoOAuthPort mercadoPagoOAuthPort;
    private final MerchantGatewayCredentialsRepositoryPort jpaRepositoryPort;

    public RenewMercadoPagoTokensService(MercadoPagoOAuthPort mercadoPagoOAuthPort,
                 MerchantGatewayCredentialsRepositoryPort jpaRepositoryPort) {
        this.mercadoPagoOAuthPort = mercadoPagoOAuthPort;
        this.jpaRepositoryPort = jpaRepositoryPort;
    }

    @Scheduled(initialDelay = 1, fixedDelay = 720, timeUnit = TimeUnit.MINUTES)
    public void renewExpiring() {
        LocalDateTime limit = LocalDateTime.now().plusDays(DAYS_BEFORE_EXPIRATION);

        for (MerchantGatewayCredentials credentials : jpaRepositoryPort.findExpiringBefore(limit)) {
            try {
                renew(credentials);
                log.info("Token Mercado pago renovado merchantId={}", credentials.getMerchantId());
            } catch (Exception ex) {
                log.error("Renovação do token mercado pago falhou merchantId[{} motivo={}",
                        credentials.getMerchantId(), ex.getMessage());
            }
        }

    }

    private void renew(MerchantGatewayCredentials credentials) {
        MerchantGatewayCredentials renovar = mercadoPagoOAuthPort.refreshToken(credentials.getRefreshToken());

        credentials.setAccessToken(renovar.getAccessToken());
        if (renovar.getRefreshToken() != null) {
            credentials.setRefreshToken(renovar.getRefreshToken());
        }

        credentials.setExpiresAt(renovar.getExpiresAt());
        credentials.setUpdatedAt(renovar.getUpdatedAt());

        jpaRepositoryPort.save(credentials);
    }
}
