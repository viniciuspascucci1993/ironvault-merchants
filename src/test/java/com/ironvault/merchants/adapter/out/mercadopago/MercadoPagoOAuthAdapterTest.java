package com.ironvault.merchants.adapter.out.mercadopago;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MercadoPagoOAuthAdapterTest {

    @Test
    void trocaCodePeloToken() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer mercadoPago = MockRestServiceServer.bindTo(restTemplate).build();

        MercadoPagoOAuthAdapter adapter = new MercadoPagoOAuthAdapter(restTemplate);
        ReflectionTestUtils.setField(adapter, "clientId", "123");
        ReflectionTestUtils.setField(adapter, "clientSecret", "segredo-falso");

        mercadoPago.expect(requestTo("https://api.mercadopago.com/oauth/token"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.code").value("codigo"))
                .andExpect(jsonPath("$.grant_type").value("authorization_code"))
                .andRespond(withSuccess("""
                        {"access_token":"TEST-acesso","refresh_token":"TEST-renovacao","user_id":987654,"expires_in":15552000}
                        """, MediaType.APPLICATION_JSON));

        var credentials = adapter.exchangeCodeForToken("codigo", "http://localhost/callback");

        assertThat(credentials.getAccessToken()).isEqualTo("TEST-acesso");
        assertThat(credentials.getRefreshToken()).isEqualTo("TEST-renovacao");
        assertThat(credentials.getMpUserId()).isEqualTo("987654");
        mercadoPago.verify();
    }

    @Test
    void renovaComOsNomesQueOMercadoPagoEspera() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer mercadoPago = MockRestServiceServer.bindTo(restTemplate).build();
        MercadoPagoOAuthAdapter adapter = new MercadoPagoOAuthAdapter(restTemplate);

        mercadoPago.expect(requestTo("https://api.mercadopago.com/oauth/token"))
                .andExpect(jsonPath("$.grant_type").value("refresh_token"))
                .andExpect(jsonPath("$.refresh_token").value("TEST-velho"))
                .andRespond(withSuccess("""
                        {"access_token":"TEST-novo","refresh_token":"TEST-outro","expires_in":15552000}
                        """, MediaType.APPLICATION_JSON));

        assertThat(adapter.refreshToken("TEST-velho").getAccessToken()).isEqualTo("TEST-novo");
        mercadoPago.verify();
    }
}
