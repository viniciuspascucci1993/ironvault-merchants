package com.ironvault.merchants.adapter.out.persistence;

import com.ironvault.merchants.adapter.out.entity.MerchantGatewayCredentialsEntity;
import com.ironvault.merchants.domain.model.MerchantGatewayCredentials;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TokenCipherTest {

    private final TokenCipher cipher = new TokenCipher(Base64.getEncoder().encodeToString(new byte[32]));
    private final UUID merchantId = UUID.randomUUID();

    @Test
    void criptografaEAbreDeVolta() {
        String primeiro = cipher.encrypt("TEST-token", merchantId);
        String segundo = cipher.encrypt("TEST-token", merchantId);

        assertThat(primeiro).startsWith("v1:").doesNotContain("TEST-token").isNotEqualTo(segundo);
        assertThat(cipher.decrypt(primeiro, merchantId)).isEqualTo("TEST-token");
    }

    @Test
    void tokenDeUmLojistaNaoAbreParaOutro() {
        String token = cipher.encrypt("TEST-token", merchantId);

        assertThatThrownBy(() -> cipher.decrypt(token, UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aceitaTokenAntigoENulo() {
        assertThat(cipher.decrypt("TEST-antigo", merchantId)).isEqualTo("TEST-antigo");
        assertThat(cipher.encrypt(null, merchantId)).isNull();
        assertThat(cipher.decrypt(null, merchantId)).isNull();
    }

    @Test
    void recusaChaveDeTamanhoErrado() {
        assertThatThrownBy(() -> new TokenCipher(Base64.getEncoder().encodeToString(new byte[16])))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void bancoRecebeCriptografadoEDominioRecebeAberto() {
        MerchantGatewayCredentialsJpaRepository jpa = mock(MerchantGatewayCredentialsJpaRepository.class);
        when(jpa.save(any())).thenAnswer(call -> call.getArgument(0));

        MerchantGatewayCredentials salva = new MerchantGatewayCredentialsRepositoryAdapter(jpa, cipher)
                .save(MerchantGatewayCredentials.create(merchantId, "TEST-token", "TEST-refresh", "1", LocalDateTime.now()));

        ArgumentCaptor<MerchantGatewayCredentialsEntity> entity =
                ArgumentCaptor.forClass(MerchantGatewayCredentialsEntity.class);
        verify(jpa).save(entity.capture());
        assertThat(entity.getValue().getAccessToken()).startsWith("v1:");
        assertThat(entity.getValue().getRefreshToken()).startsWith("v1:");
        assertThat(salva.getAccessToken()).isEqualTo("TEST-token");
        assertThat(salva.getRefreshToken()).isEqualTo("TEST-refresh");
    }
}
