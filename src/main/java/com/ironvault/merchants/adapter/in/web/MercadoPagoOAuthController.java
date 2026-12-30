package com.ironvault.merchants.adapter.in.web;

import com.ironvault.merchants.domain.model.MerchantGatewayCredentials;
import com.ironvault.merchants.domain.port.in.ConnectMerchantMercadoPagoAccountUseCase;
import com.ironvault.merchants.domain.port.in.OAuthStateUseCase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/merchants/mercadopago")
public class MercadoPagoOAuthController {

    private final ConnectMerchantMercadoPagoAccountUseCase connectMerchantMercadoPagoAccountUseCase;
    private final OAuthStateUseCase oauthStateUseCase;

    @Value("${app.auth.internal-api-key}")
    private String internalApiKey;

    @Value("${app.backoffice.url}")
    private String backofficeUrl;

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
    public ResponseEntity<Void> handleCallback(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "state", required = false) String state) {

        // Sem code , o lojista não autorizou a conexão
        if (code == null || state == null) {
            return backToBackoffice("recusado");
        }

        try {
            UUID merchantId = oauthStateUseCase.consume(state);
            connectMerchantMercadoPagoAccountUseCase.connect(merchantId, code, redirectUri);
            log.info("MercadoPago connected merchantId={}", merchantId);
            return backToBackoffice("conectado");
        } catch (Exception ex) {
            log.error("Mercado Pago connection failed reason={}", ex.getMessage());
            return backToBackoffice("erro");
        }
    }

    private ResponseEntity<Void> backToBackoffice(String status) {
        URI destination = URI.create(backofficeUrl + "/mercadopago/retorno?status=" + status);
        return ResponseEntity.status(HttpStatus.FOUND).location(destination).build();
    }


}
