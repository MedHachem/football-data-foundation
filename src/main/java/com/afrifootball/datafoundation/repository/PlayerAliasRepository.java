package com.afrifootball.datafoundation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.afrifootball.datafoundation.entity.PlayerAlias;

public interface PlayerAliasRepository extends JpaRepository<PlayerAlias, Long> {

    List<PlayerAlias> findByPlayer_Id(Long playerId);

    /** Matches an alias whose normalized form starts with the given pattern (see PlayerRepository for why the '%' is pre-appended by the caller). */
    @Query("SELECT a FROM PlayerAlias a WHERE a.normalizedAlias LIKE :pattern")
    List<PlayerAlias> findByNormalizedAliasLike(@Param("pattern") String pattern);
}
