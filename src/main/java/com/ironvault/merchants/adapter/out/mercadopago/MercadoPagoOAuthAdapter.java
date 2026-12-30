package com.ironvault.merchants.adapter.out.mercadopago;

import tools.jackson.databind.JsonNode;
import com.ironvault.merchants.domain.model.MerchantGatewayCredentials;
import com.ironvault.merchants.domain.port.out.MercadoPagoOAuthPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class MercadoPagoOAuthAdapter implements MercadoPagoOAuthPort {

    private static final String TOKEN_URL = "https://api.mercadopago.com/oauth/token";

    private final RestTemplate restTemplate;

    @Value("${mercadopago.client-id}")
    private String clientId;

    @Value("${mercadopago.client-secret}")
    private String clientSecret;

    public MercadoPagoOAuthAdapter(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public MerchantGatewayCredentials exchangeCodeForToken(String code, String redirectUri) {
        Map<String, String> body = new HashMap<>();
        body.put("grant_type", "authorization_code");
        body.put("code", code);
        body.put("redirect_uri", redirectUri);
        return requestToken(body);
    }

    @Override
    public MerchantGatewayCredentials refreshToken(String refreshToken) {
        Map<String, String> body = new HashMap<>();
        body.put("grant_type", "refresh_token");
        body.put("refresh_token", refreshToken);
        return requestToken(body);
    }

    private MerchantGatewayCredentials requestToken(Map<String, String> body) {
        body.put("client_id", clientId);
        body.put("client_secret", clientSecret);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        JsonNode response = restTemplate.postForObject(TOKEN_URL, new HttpEntity<>(body, headers), JsonNode.class);

        if (response == null || !response.has("access_token")) {
            throw new IllegalStateException("Resposta do Mercado Pago sem access_token");
        }

        String accessToken = response.get("access_token").asString();
        String refreshToken = response.has("refresh_token") ? response.get("refresh_token").asString() : null;
        String mpUserId = response.has("user_id") ? response.get("user_id").asString() : null;
        long expiresInSeconds = response.has("expires_in") ? response.get("expires_in").asLong() : 0;

        return MerchantGatewayCredentials.create(
                UUID.randomUUID(),
                accessToken,
                refreshToken,
                mpUserId,
                LocalDateTime.now().plusSeconds(expiresInSeconds)
        );
    }
}
