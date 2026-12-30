package com.ironvault.merchants.application;

import com.ironvault.merchants.domain.model.MerchantGatewayCredentials;
import com.ironvault.merchants.domain.port.out.MercadoPagoOAuthPort;
import com.ironvault.merchants.domain.port.out.MerchantGatewayCredentialsRepositoryPort;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RenewMercadoPagoTokensServiceTest {

    private final MercadoPagoOAuthPort mercadoPago = mock(MercadoPagoOAuthPort.class);
    private final MerchantGatewayCredentialsRepositoryPort repository =
            mock(MerchantGatewayCredentialsRepositoryPort.class);
    private final RenewMercadoPagoTokensService service =
            new RenewMercadoPagoTokensService(mercadoPago, repository);

    @Test
    void renovaEGuardaOsTokensNovos() {
        MerchantGatewayCredentials loja = credenciais("acesso-velho", "renovacao-velha");
        when(repository.findExpiringBefore(any())).thenReturn(List.of(loja));
        when(mercadoPago.refreshToken("renovacao-velha"))
                .thenReturn(credenciais("acesso-novo", "renovacao-nova"));

        service.renewExpiring();

        verify(repository).save(loja);
        assertThat(loja.getAccessToken()).isEqualTo("acesso-novo");
        assertThat(loja.getRefreshToken()).isEqualTo("renovacao-nova");
    }

    @Test
    void falhaDeUmLojistaNaoImpedeOsOutros() {
        MerchantGatewayCredentials comFalha = credenciais("a", "renovacao-invalida");
        MerchantGatewayCredentials boa = credenciais("b", "renovacao-boa");
        when(repository.findExpiringBefore(any())).thenReturn(List.of(comFalha, boa));
        when(mercadoPago.refreshToken("renovacao-invalida")).thenThrow(new IllegalStateException("recusado"));
        when(mercadoPago.refreshToken("renovacao-boa")).thenReturn(credenciais("novo", "nova"));

        service.renewExpiring();

        verify(repository, never()).save(comFalha);
        verify(repository).save(boa);
    }

    private MerchantGatewayCredentials credenciais(String acesso, String renovacao) {
        return MerchantGatewayCredentials.create(
                UUID.randomUUID(), acesso, renovacao, "1", LocalDateTime.now().plusDays(10));
    }
}