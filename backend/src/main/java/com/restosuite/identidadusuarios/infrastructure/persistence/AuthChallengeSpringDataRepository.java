package com.restosuite.identidadusuarios.infrastructure.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthChallengeSpringDataRepository extends JpaRepository<AuthChallengeJpaEntity, UUID> {

    Optional<AuthChallengeJpaEntity> findByIdAndConsumedAtIsNull(UUID id);

    @Modifying
    @Query("UPDATE AuthChallengeJpaEntity c SET c.consumedAt = :now WHERE c.userId = :userId AND c.consumedAt IS NULL")
    void invalidateOpenChallengesForUser(@Param("userId") UUID userId, @Param("now") Instant now);
}
