package com.afrifootball.datafoundation.bingo.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.bingo.dto.BingoDtoMapper;
import com.afrifootball.datafoundation.bingo.dto.CandidatePlayerDto;
import com.afrifootball.datafoundation.bingo.entity.BingoCategoryCode;
import com.afrifootball.datafoundation.bingo.entity.BingoCell;
import com.afrifootball.datafoundation.bingo.entity.BingoChallenge;
import com.afrifootball.datafoundation.bingo.entity.BingoGameSession;
import com.afrifootball.datafoundation.bingo.entity.BingoPlayerAnswer;
import com.afrifootball.datafoundation.bingo.entity.BingoResult;
import com.afrifootball.datafoundation.bingo.entity.BingoSessionStatus;
import com.afrifootball.datafoundation.bingo.repository.BingoCellRepository;
import com.afrifootball.datafoundation.bingo.repository.BingoGameSessionRepository;
import com.afrifootball.datafoundation.bingo.repository.BingoPlayerAnswerRepository;
import com.afrifootball.datafoundation.bingo.repository.BingoResultRepository;
import com.afrifootball.datafoundation.dto.EligibilityResult;
import com.afrifootball.datafoundation.entity.Player;
import com.afrifootball.datafoundation.entity.VerificationStatus;
import com.afrifootball.datafoundation.exception.ConflictException;
import com.afrifootball.datafoundation.exception.NotFoundException;
import com.afrifootball.datafoundation.repository.PlayerClubHistoryRepository;
import com.afrifootball.datafoundation.repository.PlayerCompetitionParticipationRepository;
import com.afrifootball.datafoundation.repository.PlayerRepository;
import com.afrifootball.datafoundation.repository.PlayerTrophyRepository;
import com.afrifootball.datafoundation.service.PlayerEligibilityService;

/**
 * Session lifecycle and answer validation - the authoritative rule engine for Football
 * Bingo. The Angular client sends only {@code sessionId}/{@code cellId}/{@code playerId}
 * (plus its own {@code participantId} for ownership); every fact used to decide correctness
 * or eligibility is looked up here, from the database, never trusted from the request.
 *
 * <h2>Invalid vs. incorrect vs. locked (player-first flow)</h2>
 * A submission is rejected before anything is persisted (no slot consumed) if: the session
 * doesn't belong to the caller, the session isn't {@code IN_PROGRESS} (already completed,
 * or the challenge's deadline has passed - checked lazily on every call via
 * {@link #expireIfPastDeadline}), the cell doesn't belong to this session's challenge, the
 * cell is already CORRECTLY answered, the player doesn't exist, the player fails the
 * challenge's verification-status policy, or the player was already used elsewhere in this
 * grid. Only once all of that passes does a {@link BingoPlayerAnswer} row get written -
 * correct or not.
 * <p>
 * A cell is NOT locked by an incorrect guess (see V27): the backend proposes one candidate
 * player at a time, and a wrong guess on a cell doesn't mean no other candidate could ever
 * correctly fill it, so the cell stays open for a later attempt. A player IS "spent" the
 * moment they're used anywhere in the grid, right or wrong - that part is unchanged.
 *
 * <h2>Concurrency</h2>
 * The pre-checks above are re-validated by unique constraints/indexes at insert time
 * ({@code uq_bingo_answer_session_cell_correct} - a cell can have many incorrect rows but at
 * most one correct one - and {@code uq_bingo_answer_session_player}) - if two requests race
 * past the pre-checks, exactly one insert succeeds and the other's
 * {@link DataIntegrityViolationException} is translated to a 409, not a 500.
 */
@Service
public class BingoAnswerService {

    /** Flat bonus added when every one of the grid's cells is answered correctly. */
    static final int COMPLETION_BONUS = 50;

    private final BingoGameSessionRepository sessionRepository;
    private final BingoCellRepository cellRepository;
    private final BingoPlayerAnswerRepository answerRepository;
    private final BingoResultRepository resultRepository;
    private final PlayerRepository playerRepository;
    private final PlayerClubHistoryRepository clubHistoryRepository;
    private final PlayerCompetitionParticipationRepository participationRepository;
    private final PlayerTrophyRepository trophyRepository;
    private final PlayerEligibilityService eligibilityService;
    private final BingoChallengeService challengeService;

    public BingoAnswerService(BingoGameSessionRepository sessionRepository, BingoCellRepository cellRepository,
                               BingoPlayerAnswerRepository answerRepository, BingoResultRepository resultRepository,
                               PlayerRepository playerRepository, PlayerClubHistoryRepository clubHistoryRepository,
                               PlayerCompetitionParticipationRepository participationRepository,
                               PlayerTrophyRepository trophyRepository, PlayerEligibilityService eligibilityService,
                               BingoChallengeService challengeService) {
        this.sessionRepository = sessionRepository;
        this.cellRepository = cellRepository;
        this.answerRepository = answerRepository;
        this.resultRepository = resultRepository;
        this.playerRepository = playerRepository;
        this.clubHistoryRepository = clubHistoryRepository;
        this.participationRepository = participationRepository;
        this.trophyRepository = trophyRepository;
        this.eligibilityService = eligibilityService;
        this.challengeService = challengeService;
    }

    @Transactional
    public BingoGameSession getOrCreateSession(Long challengeId, UUID participantId) {
        return sessionRepository.findByChallenge_IdAndParticipantId(challengeId, participantId)
                .orElseGet(() -> createSession(challengeId, participantId));
    }

    @Transactional
    public BingoPlayerAnswer submitAnswer(Long sessionId, UUID participantId, Long cellId, Long playerId) {
        BingoGameSession session = loadOwnedSession(sessionId, participantId);
        expireIfPastDeadline(session);

        if (session.getStatus() != BingoSessionStatus.IN_PROGRESS) {
            throw new ConflictException("This session is no longer accepting answers (status: " + session.getStatus() + ")");
        }

        BingoCell cell = cellRepository.findById(cellId)
                .orElseThrow(() -> new NotFoundException("Bingo cell not found: " + cellId));
        if (!cell.getChallenge().getId().equals(session.getChallenge().getId())) {
            throw new ConflictException("This cell does not belong to this session's challenge");
        }
        if (answerRepository.existsBySession_IdAndCell_IdAndCorrectTrue(sessionId, cellId)) {
            throw new ConflictException("This cell has already been correctly answered in this session");
        }

        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Player not found: " + playerId));

        if (player.getVerificationStatus().ordinal() < session.getChallenge().getMinVerificationStatus().ordinal()) {
            throw new ConflictException("Player does not meet this challenge's verification policy (requires at least "
                    + session.getChallenge().getMinVerificationStatus() + ", player is " + player.getVerificationStatus() + ")");
        }
        if (answerRepository.existsBySession_IdAndPlayer_Id(sessionId, playerId)) {
            throw new ConflictException("This player has already been used elsewhere in this grid");
        }

        BingoPlayerAnswer answer = new BingoPlayerAnswer();
        answer.setSession(session);
        answer.setCell(cell);
        answer.setPlayer(player);
        boolean correct = isCorrect(cell, playerId);
        answer.setCorrect(correct);
        answer.setPointsAwarded(correct ? cell.getPoints() : 0);
        answer.setSubmittedAt(Instant.now());

        try {
            answer = answerRepository.save(answer);
        } catch (DataIntegrityViolationException concurrentConflict) {
            throw new ConflictException("This cell or player was just used by a concurrent submission");
        }

        maybeCompleteSession(session);
        return answer;
    }

    /**
     * One randomly-picked player who satisfies at least one of this session's still-unanswered
     * cells (which one is never disclosed - see {@link CandidatePlayerDto}'s javadoc). This is
     * the server-side half of the player-first flow: the client shows this player and lets the
     * participant pick a cell, then submits exactly the same {@link #submitAnswer} call as
     * before - this method only decides WHICH player to propose, never whether a submission is
     * correct.
     */
    @Transactional
    public CandidatePlayerDto getCandidatePlayer(Long sessionId, UUID participantId) {
        BingoGameSession session = loadOwnedSession(sessionId, participantId);
        expireIfPastDeadline(session);
        if (session.getStatus() != BingoSessionStatus.IN_PROGRESS) {
            throw new ConflictException("This session is no longer accepting answers (status: " + session.getStatus() + ")");
        }

        List<BingoPlayerAnswer> answers = answerRepository.findBySession_Id(sessionId);
        // A cell with only incorrect attempts is still "unanswered" - it stays in the candidate
        // pool for a future (different) player. Every attempted player, right or wrong, is
        // "used" either way (see class javadoc).
        Set<Long> answeredCellIds = answers.stream()
                .filter(BingoPlayerAnswer::isCorrect)
                .map(a -> a.getCell().getId())
                .collect(Collectors.toSet());
        Set<Long> usedPlayerIds = answers.stream().map(a -> a.getPlayer().getId()).collect(Collectors.toSet());

        List<BingoCell> unansweredCells = cellRepository.findByChallenge_IdOrderByRowIndexAscColIndexAsc(session.getChallenge().getId())
                .stream()
                .filter(cell -> !answeredCellIds.contains(cell.getId()))
                .toList();

        VerificationStatus minStatus = session.getChallenge().getMinVerificationStatus();
        Map<Long, Player> pool = new LinkedHashMap<>();
        for (BingoCell cell : unansweredCells) {
            for (Player candidate : eligiblePlayersForCell(cell)) {
                if (!usedPlayerIds.contains(candidate.getId())
                        && candidate.getVerificationStatus().ordinal() >= minStatus.ordinal()) {
                    pool.putIfAbsent(candidate.getId(), candidate);
                }
            }
        }

        if (pool.isEmpty()) {
            throw new NotFoundException("No eligible candidate players remain for session: " + sessionId);
        }

        List<Player> players = new ArrayList<>(pool.values());
        Player chosen = players.get(ThreadLocalRandom.current().nextInt(players.size()));
        return BingoDtoMapper.toCandidatePlayerDto(chosen, players.size());
    }

    private List<Player> eligiblePlayersForCell(BingoCell cell) {
        return switch (cell.getCategory().getCode()) {
            case CLUB -> clubHistoryRepository.findDistinctPlayersByClubId(cell.getClub().getId());
            case NATIONALITY -> playerRepository.findByNationalityIdOrSecondaryNationalityId(cell.getCountry().getId());
            case COMPETITION -> participationRepository.findDistinctPlayersByCompetitionId(cell.getCompetition().getId());
            case TROPHY -> trophyRepository.findDistinctPlayersByCompetitionId(cell.getCompetition().getId());
            case POSITION -> playerRepository.findByPrimaryPosition_Code(cell.getPlayerPosition().getCode());
        };
    }

    @Transactional
    public BingoGameSession getProgress(Long sessionId, UUID participantId) {
        BingoGameSession session = loadOwnedSession(sessionId, participantId);
        expireIfPastDeadline(session);
        return session;
    }

    @Transactional(readOnly = true)
    public List<BingoPlayerAnswer> getAnswers(Long sessionId, UUID participantId) {
        loadOwnedSession(sessionId, participantId);
        return answerRepository.findBySession_Id(sessionId);
    }

    @Transactional
    public BingoResult getResult(Long sessionId, UUID participantId) {
        BingoGameSession session = loadOwnedSession(sessionId, participantId);
        expireIfPastDeadline(session);
        return resultRepository.findBySession_Id(sessionId)
                .orElseThrow(() -> new ConflictException(
                        "This session has not finished yet (status: " + session.getStatus() + ")"));
    }

    @Transactional(readOnly = true)
    public Page<BingoResult> getHistory(UUID participantId, Pageable pageable) {
        return resultRepository.findByParticipantIdOrderByCompletedAtDesc(participantId, pageable);
    }

    private BingoGameSession createSession(Long challengeId, UUID participantId) {
        BingoChallenge challenge = challengeService.getChallenge(challengeId);
        BingoGameSession session = new BingoGameSession();
        session.setChallenge(challenge);
        session.setParticipantId(participantId);
        session.setStatus(BingoSessionStatus.IN_PROGRESS);
        session.setStartedAt(Instant.now());
        try {
            return sessionRepository.save(session);
        } catch (DataIntegrityViolationException raceLost) {
            return sessionRepository.findByChallenge_IdAndParticipantId(challengeId, participantId)
                    .orElseThrow(() -> raceLost);
        }
    }

    /** Same 404 whether the session doesn't exist or belongs to someone else - never confirm a session id's owner to a guesser. */
    private BingoGameSession loadOwnedSession(Long sessionId, UUID participantId) {
        BingoGameSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new NotFoundException("Bingo session not found: " + sessionId));
        if (!session.getParticipantId().equals(participantId)) {
            throw new NotFoundException("Bingo session not found: " + sessionId);
        }
        return session;
    }

    private void expireIfPastDeadline(BingoGameSession session) {
        if (session.getStatus() == BingoSessionStatus.IN_PROGRESS
                && Instant.now().isAfter(session.getChallenge().getExpiresAt())) {
            finalizeSession(session, BingoSessionStatus.EXPIRED);
        }
    }

    private void maybeCompleteSession(BingoGameSession session) {
        // Correctly-answered cells, not "rows in bingo_player_answer" - a cell can accumulate
        // several incorrect attempts without ever counting toward completion (see V27).
        long resolved = answerRepository.countBySession_IdAndCorrectTrue(session.getId());
        long totalCells = cellRepository.countByChallenge_Id(session.getChallenge().getId());
        if (resolved >= totalCells) {
            finalizeSession(session, BingoSessionStatus.COMPLETED);
        }
    }

    private void finalizeSession(BingoGameSession session, BingoSessionStatus finalStatus) {
        if (session.getStatus() != BingoSessionStatus.IN_PROGRESS) {
            return; // already finalized - idempotent
        }
        Instant now = Instant.now();
        session.setStatus(finalStatus);
        session.setCompletedAt(now);
        sessionRepository.save(session);

        List<BingoPlayerAnswer> answers = answerRepository.findBySession_Id(session.getId());
        // Actual cell count, not gridSize^2: always equal for a real 16-cell generated
        // challenge, but this stays correct for any challenge regardless of how it was built.
        int totalCells = (int) cellRepository.countByChallenge_Id(session.getChallenge().getId());
        int correctCount = (int) answers.stream().filter(BingoPlayerAnswer::isCorrect).count();
        int totalScore = answers.stream().mapToInt(BingoPlayerAnswer::getPointsAwarded).sum();
        if (correctCount == totalCells) {
            totalScore += COMPLETION_BONUS;
        }

        BingoResult result = new BingoResult();
        result.setSession(session);
        result.setChallenge(session.getChallenge());
        result.setParticipantId(session.getParticipantId());
        result.setCorrectCount(correctCount);
        result.setTotalCells(totalCells);
        result.setTotalScore(totalScore);
        result.setCompletedAt(now);
        result.setDurationSeconds((int) Duration.between(session.getStartedAt(), now).getSeconds());
        resultRepository.save(result);
    }

    private boolean isCorrect(BingoCell cell, Long playerId) {
        BingoCategoryCode code = cell.getCategory().getCode();
        EligibilityResult result = switch (code) {
            case CLUB -> eligibilityService.checkClubHistoryEligibility(playerId, cell.getClub().getId());
            case NATIONALITY -> eligibilityService.checkNationalityEligibility(playerId, cell.getCountry().getId());
            case COMPETITION -> eligibilityService.checkCompetitionHistoryEligibility(playerId, cell.getCompetition().getId());
            case TROPHY -> eligibilityService.checkTrophyEligibility(playerId, cell.getCompetition().getId());
            case POSITION -> eligibilityService.checkPositionEligibility(playerId, cell.getPlayerPosition().getCode());
        };
        return result.eligible();
    }
}
