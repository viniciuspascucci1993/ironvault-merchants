package com.ironvault.merchants.adapter.out.persistence;

import com.ironvault.merchants.adapter.out.entity.OAuthStateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface OAuthStateJpaRepository extends JpaRepository<OAuthStateEntity, String> {

    @Modifying
    @Query("DELETE FROM OAuthStateEntity s WHERE s.state = :state")
    int deleteByState(@Param("state") String state);

    @Modifying
    @Query("DELETE FROM OAuthStateEntity s WHERE s.expiresAt < :now")
    int deleteExpired(@Param("now") LocalDateTime now);
}
