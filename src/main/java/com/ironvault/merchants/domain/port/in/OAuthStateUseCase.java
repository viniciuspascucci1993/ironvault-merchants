package com.ironvault.merchants.domain.port.in;

import java.util.UUID;

public interface OAuthStateUseCase {

    /** Gera um código aleatório, de uso único, ligado ao lojista que está conectando a conta. */
    String create(UUID merchantId);

    /** Valida e descarta o código, devolvendo o lojista a quem ele pertence. */
    UUID consume(String state);
}
