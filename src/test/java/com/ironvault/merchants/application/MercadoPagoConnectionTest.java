package com.ironvault.merchants.application;

import com.ironvault.merchants.domain.model.MerchantGatewayCredentials;
import com.ironvault.merchants.domain.port.out.MercadoPagoOAuthPort;
import com.ironvault.merchants.domain.port.out.MerchantGatewayCredentialsRepositoryPort;
import com.ironvault.merchants.domain.port.out.OAuthStateRepositoryPort;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MercadoPagoConnectionTest {

    private final OAuthStateRepositoryPort states = mock(OAuthStateRepositoryPort.class);
    private final OAuthStateService stateService = new OAuthStateService(states);
    private final UUID merchantId = UUID.randomUUID();

    @Test
    void stateEhAleatorioEVenceEmDezMinutos() {
        String primeiro = stateService.create(merchantId);
        String segundo = stateService.create(merchantId);

        assertThat(primeiro).hasSize(43).isNotEqualTo(segundo).doesNotContain(merchantId.toString());

        ArgumentCaptor<LocalDateTime> validade = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(states).save(eq(primeiro), eq(merchantId), validade.capture());
        assertThat(validade.getValue())
                .isBetween(LocalDateTime.now().plusMinutes(9), LocalDateTime.now().plusMinutes(10));
    }

    @Test
    void recusaStateDesconhecido() {
        when(states.consume(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stateService.consume(merchantId.toString()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reconectarAtualizaORegistroExistente() {
        MercadoPagoOAuthPort mercadoPago = mock(MercadoPagoOAuthPort.class);
        MerchantGatewayCredentialsRepositoryPort repository = mock(MerchantGatewayCredentialsRepositoryPort.class);
        MerchantGatewayCredentials antiga = credenciais("token-antigo");
        when(repository.findByMerchantId(merchantId)).thenReturn(Optional.of(antiga));
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(mercadoPago.exchangeCodeForToken("code", "uri")).thenReturn(credenciais("token-novo"));

        MerchantGatewayCredentials salva =
                new ConnectMerchantMercadoPagoAccountService(mercadoPago, repository).connect(merchantId, "code", "uri");

        assertThat(salva.getId()).isEqualTo(antiga.getId());
        assertThat(salva.getMerchantId()).isEqualTo(merchantId);
        assertThat(salva.getAccessToken()).isEqualTo("token-novo");
    }

    private MerchantGatewayCredentials credenciais(String token) {
        return MerchantGatewayCredentials.create(merchantId, token, null, "1", LocalDateTime.now());
    }
}
