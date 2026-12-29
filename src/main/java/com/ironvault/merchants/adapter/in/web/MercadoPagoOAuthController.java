package com.ironvault.merchants.adapter.in.web;

import com.ironvault.merchants.domain.model.MerchantGatewayCredentials;
import com.ironvault.merchants.domain.port.in.ConnectMerchantMercadoPagoAccountUseCase;
import com.ironvault.merchants.domain.port.in.OAuthStateUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/merchants/mercadopago")
public class MercadoPagoOAuthController {

    private final ConnectMerchantMercadoPagoAccountUseCase connectMerchantMercadoPagoAccountUseCase;
    private final OAuthStateUseCase oauthStateUseCase;

    @Value("${app.auth.internal-api-key}")
    private String internalApiKey;

    @Value("${mercadopago.client-id}")
    private String clientId;

    @Value("${mercadopago.redirect-uri}")
    private String redirectUri;

    public MercadoPagoOAuthController(ConnectMerchantMercadoPagoAccountUseCase connectMerchantMercadoPagoAccountUseCase,
                                      OAuthStateUseCase oauthStateUseCase) {
        this.connectMerchantMercadoPagoAccountUseCase = connectMerchantMercadoPagoAccountUseCase;
        this.oauthStateUseCase = oauthStateUseCase;
    }

    @GetMapping("/authorize-url/{merchantId}")
    public ResponseEntity<Map<String, String>> getAuthorizationUrl(
            @RequestHeader(value = "X-Internal-Key", required = false) String internalKey,
            @PathVariable("merchantId") UUID merchantId) {

        // Só serviços internos pedem o link: quem o gera decide a qual lojista a conta será ligada
        if (!internalApiKey.equals(internalKey)) {
            return ResponseEntity.status(401).build();
        }

        String url = "https://auth.mercadopago.com.br/authorization" +
                "?client_id=" + clientId +
                "&response_type=code" +
                "&platform_id=mp" +
                "&state=" + oauthStateUseCase.create(merchantId) +
                "&redirect_uri=" + redirectUri;

        return ResponseEntity.ok(Map.of("authorizationUrl", url));
    }

    @GetMapping("/callback")
    public ResponseEntity<Map<String, Object>> handleCallback(
            @RequestParam("code") String code,
            @RequestParam("state") String state) {

        UUID merchantId = oauthStateUseCase.consume(state);

        MerchantGatewayCredentials credentials =
                connectMerchantMercadoPagoAccountUseCase.connect(merchantId, code, redirectUri);

        return ResponseEntity.ok(Map.of(
                "connected", true,
                "merchantId", credentials.getMerchantId(),
                "mpUserId", credentials.getMpUserId()
        ));
    }
}
