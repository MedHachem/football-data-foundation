package com.afrifootball.datafoundation.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.dto.PlayerAutocompleteResultDto;
import com.afrifootball.datafoundation.dto.PlayerDtoMapper;
import com.afrifootball.datafoundation.dto.PlayerSearchCriteria;
import com.afrifootball.datafoundation.dto.PlayerSummaryDto;
import com.afrifootball.datafoundation.entity.Player;
import com.afrifootball.datafoundation.entity.PlayerClubHistory;
import com.afrifootball.datafoundation.entity.PlayerCompetitionParticipation;
import com.afrifootball.datafoundation.repository.PlayerRepository;
import com.afrifootball.datafoundation.util.NameNormalizer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

/**
 * Filtered/paginated player search and prefix autocomplete.
 *
 * <p>{@link Player} deliberately has no {@code @OneToMany} collections back to its club
 * history or competition participation (avoids any temptation to accidentally load an
 * unbounded collection) - filtering by club/competition here instead uses a correlated
 * EXISTS subquery, which Postgres can evaluate using the relevant indexes without pulling
 * the association into memory.
 */
@Service
public class PlayerSearchService {

    private final EntityManager entityManager;
    private final PlayerRepository playerRepository;

    public PlayerSearchService(EntityManager entityManager, PlayerRepository playerRepository) {
        this.entityManager = entityManager;
        this.playerRepository = playerRepository;
    }

    @Transactional(readOnly = true)
    public Page<PlayerSummaryDto> search(PlayerSearchCriteria criteria, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<Player> query = cb.createQuery(Player.class);
        Root<Player> root = query.from(Player.class);
        root.fetch("nationality", JoinType.LEFT);
        root.fetch("primaryPosition", JoinType.LEFT);
        query.select(root).distinct(true);
        query.where(buildPredicates(cb, query, root, criteria).toArray(new Predicate[0]));
        applySort(cb, query, root, pageable);

        TypedQuery<Player> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        List<Player> players = typedQuery.getResultList();

        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Player> countRoot = countQuery.from(Player.class);
        countQuery.select(cb.countDistinct(countRoot));
        countQuery.where(buildPredicates(cb, countQuery, countRoot, criteria).toArray(new Predicate[0]));
        long total = entityManager.createQuery(countQuery).getSingleResult();

        List<PlayerSummaryDto> dtos = players.stream().map(PlayerDtoMapper::toSummary).toList();
        return new PageImpl<>(dtos, pageable, total);
    }

    /**
     * Prefix autocomplete, cached since the same short prefixes get re-queried heavily as
     * a user types. Backed by {@code idx_player_normalized_name_prefix} (V9).
     */
    @Cacheable(cacheNames = "playerAutocomplete", key = "#prefix.toLowerCase() + '-' + #limit",
            condition = "#prefix != null && !#prefix.isBlank()")
    @Transactional(readOnly = true)
    public List<PlayerAutocompleteResultDto> autocomplete(String prefix, int limit) {
        if (prefix == null || prefix.isBlank()) {
            return List.of();
        }
        String pattern = NameNormalizer.normalize(prefix) + "%";
        return playerRepository.findByNormalizedNameLike(pattern, PageRequest.of(0, limit)).stream()
                .map(p -> new PlayerAutocompleteResultDto(p.getId(), p.getDisplayName(), p.getNationality().getIso3Code(),
                        p.getPrimaryPosition() != null ? p.getPrimaryPosition().getCode() : null))
                .toList();
    }

    private List<Predicate> buildPredicates(CriteriaBuilder cb, CriteriaQuery<?> query, Root<Player> root,
                                             PlayerSearchCriteria criteria) {
        List<Predicate> predicates = new ArrayList<>();

        if (criteria.nameQuery() != null && !criteria.nameQuery().isBlank()) {
            String pattern = NameNormalizer.normalize(criteria.nameQuery()) + "%";
            predicates.add(cb.like(root.get("normalizedName"), pattern));
        }
        if (criteria.nationalityIso3() != null) {
            Join<Player, ?> nationality = root.join("nationality", JoinType.LEFT);
            predicates.add(cb.equal(nationality.get("iso3Code"), criteria.nationalityIso3()));
        }
        if (criteria.positionCode() != null) {
            Join<Player, ?> position = root.join("primaryPosition", JoinType.LEFT);
            predicates.add(cb.equal(position.get("code"), criteria.positionCode()));
        }
        if (criteria.verificationStatus() != null) {
            predicates.add(cb.equal(root.get("verificationStatus"), criteria.verificationStatus()));
        }
        if (criteria.syntheticOnly() != null) {
            predicates.add(cb.equal(root.get("synthetic"), criteria.syntheticOnly()));
        }
        if (criteria.clubId() != null) {
            Subquery<Long> sub = query.subquery(Long.class);
            Root<PlayerClubHistory> historyRoot = sub.from(PlayerClubHistory.class);
            sub.select(cb.literal(1L));
            sub.where(cb.equal(historyRoot.get("player"), root),
                    cb.equal(historyRoot.get("club").get("id"), criteria.clubId()));
            predicates.add(cb.exists(sub));
        }
        if (criteria.competitionId() != null) {
            Subquery<Long> sub = query.subquery(Long.class);
            Root<PlayerCompetitionParticipation> participationRoot = sub.from(PlayerCompetitionParticipation.class);
            sub.select(cb.literal(1L));
            sub.where(cb.equal(participationRoot.get("player"), root),
                    cb.equal(participationRoot.get("competitionSeason").get("competition").get("id"),
                            criteria.competitionId()));
            predicates.add(cb.exists(sub));
        }
        return predicates;
    }

    private void applySort(CriteriaBuilder cb, CriteriaQuery<Player> query, Root<Player> root, Pageable pageable) {
        if (pageable.getSort().isSorted()) {
            List<Order> orders = new ArrayList<>();
            pageable.getSort().forEach(order -> {
                Path<Object> path = root.get(order.getProperty());
                orders.add(order.isAscending() ? cb.asc(path) : cb.desc(path));
            });
            query.orderBy(orders);
        } else {
            query.orderBy(cb.asc(root.get("normalizedName")));
        }
    }
}
