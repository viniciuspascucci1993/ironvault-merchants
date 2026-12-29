package com.ironvault.merchants.domain.port.out;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface OAuthStateRepositoryPort {

    void save(String state, UUID merchantId, LocalDateTime expiresAt);

    /** Remove o código e devolve o lojista, só se ele existir e ainda não tiver vencido. */
    Optional<UUID> consume(String state, LocalDateTime now);
}
