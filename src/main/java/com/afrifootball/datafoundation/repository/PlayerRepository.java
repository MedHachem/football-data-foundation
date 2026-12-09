package com.afrifootball.datafoundation.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.afrifootball.datafoundation.entity.Player;

public interface PlayerRepository extends JpaRepository<Player, Long>, JpaSpecificationExecutor<Player> {

    @EntityGraph(attributePaths = {"nationality", "secondaryNationality", "primaryPosition"})
    @Override
    Optional<Player> findById(Long id);

    @EntityGraph(attributePaths = {"nationality", "primaryPosition"})
    @Override
    Page<Player> findAll(Pageable pageable);

    /**
     * Prefix autocomplete over the diacritic-insensitive normalized_name column, backed by
     * the text_pattern_ops btree index (idx_player_normalized_name_prefix, V9). The caller
     * passes the full pattern (e.g. {@code "mo" + "%"}) as a single bound value rather than
     * concatenating a wildcard in JPQL/SQL - Postgres can only plan an index range scan for
     * LIKE when the matched prefix is known at bind time, not when it's computed in-query.
     */
    @EntityGraph(attributePaths = {"nationality", "primaryPosition"})
    @Query("SELECT p FROM Player p WHERE p.normalizedName LIKE :pattern ORDER BY p.normalizedName")
    List<Player> findByNormalizedNameLike(@Param("pattern") String pattern, Pageable pageable);

    /** How many players hold this nationality (primary) - used by Bingo's challenge generator to size a NATIONALITY cell's pool. */
    long countByNationality_Id(Long countryId);

    /** How many players primarily play this position - used by Bingo's challenge generator to size a POSITION cell's pool. */
    long countByPrimaryPosition_Code(String positionCode);

    /** Bingo's "candidate player" picker: every player holding this nationality, primary or secondary. */
    @EntityGraph(attributePaths = {"nationality", "primaryPosition"})
    @Query("SELECT p FROM Player p WHERE p.nationality.id = :countryId OR p.secondaryNationality.id = :countryId")
    List<Player> findByNationalityIdOrSecondaryNationalityId(@Param("countryId") Long countryId);

    /** Bingo's "candidate player" picker: every player whose primary position is this code. */
    @EntityGraph(attributePaths = {"nationality", "primaryPosition"})
    List<Player> findByPrimaryPosition_Code(String positionCode);
}
