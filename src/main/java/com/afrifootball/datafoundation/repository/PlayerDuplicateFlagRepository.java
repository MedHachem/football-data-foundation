package com.afrifootball.datafoundation.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.afrifootball.datafoundation.entity.DuplicateFlagStatus;
import com.afrifootball.datafoundation.entity.PlayerDuplicateFlag;

public interface PlayerDuplicateFlagRepository extends JpaRepository<PlayerDuplicateFlag, Long> {

    List<PlayerDuplicateFlag> findByStatus(DuplicateFlagStatus status);

    /**
     * Pairs are stored with (playerA, playerB) in an arbitrary order - checked against
     * both orderings so a candidate is never flagged twice (mirrors the DB's
     * uq_player_duplicate_pair LEAST/GREATEST unique index, V16).
     */
    @Query("""
            SELECT f FROM PlayerDuplicateFlag f
            WHERE (f.playerA.id = :idA AND f.playerB.id = :idB)
               OR (f.playerA.id = :idB AND f.playerB.id = :idA)
            """)
    Optional<PlayerDuplicateFlag> findExistingPair(@Param("idA") Long idA, @Param("idB") Long idB);
}
