package com.ironvault.merchants.adapter.out.persistence;

import com.ironvault.merchants.adapter.out.entity.MerchantGatewayCredentialsEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Ao subir, criptografa os tokens que foram gravados em texto puro por versões antigas. */
@Component
@Slf4j
public class LegacyTokenEncryptionRunner implements ApplicationRunner {

    private final MerchantGatewayCredentialsJpaRepository jpaRepository;
    private final TokenCipher tokenCipher;

    public LegacyTokenEncryptionRunner(MerchantGatewayCredentialsJpaRepository jpaRepository,
                                       TokenCipher tokenCipher) {
        this.jpaRepository = jpaRepository;
        this.tokenCipher = tokenCipher;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<MerchantGatewayCredentialsEntity> legacy = jpaRepository.findAll().stream()
                .filter(entity -> !tokenCipher.isEncrypted(entity.getAccessToken()))
                .toList();

        legacy.forEach(entity -> {
            entity.setAccessToken(tokenCipher.encrypt(entity.getAccessToken(), entity.getMerchantId()));
            entity.setRefreshToken(tokenCipher.encrypt(entity.getRefreshToken(), entity.getMerchantId()));
        });
        jpaRepository.saveAll(legacy);

        if (!legacy.isEmpty()) {
            log.info("Encrypted {} legacy merchant credentials", legacy.size());
        }
    }
}
