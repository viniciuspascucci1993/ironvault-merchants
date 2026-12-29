package com.ironvault.merchants.adapter.out.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "oauth_states")
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class OAuthStateEntity {

    @Id
    private String state;

    @Column(name = "merchant_id", nullable = false)
    private UUID merchantId;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
}
