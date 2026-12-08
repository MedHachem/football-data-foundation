package com.afrifootball.datafoundation.bingo.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
import com.afrifootball.datafoundation.exception.ConflictException;
import com.afrifootball.datafoundation.exception.NotFoundException;
import com.afrifootball.datafoundation.repository.PlayerRepository;
import com.afrifootball.datafoundation.service.PlayerEligibilityService;

/**
 * Session lifecycle and answer validation - the authoritative rule engine for Football
 * Bingo. The Angular client sends only {@code sessionId}/{@code cellId}/{@code playerId}
 * (plus its own {@code participantId} for ownership); every fact used to decide correctness
 * or eligibility is looked up here, from the database, never trusted from the request.
 *
 * <h2>Invalid vs. incorrect</h2>
 * A submission is rejected before anything is persisted (no slot consumed) if: the session
 * doesn't belong to the caller, the session isn't {@code IN_PROGRESS} (already completed,
 * or the challenge's deadline has passed - checked lazily on every call via
 * {@link #expireIfPastDeadline}), the cell doesn't belong to this session's challenge, the
 * cell was already answered, the player doesn't exist, the player fails the challenge's
 * verification-status policy, or the player was already used elsewhere in this grid. Only
 * once all of that passes does a {@link BingoPlayerAnswer} row get written - correct or not.
 *
 * <h2>Concurrency</h2>
 * The pre-checks above are re-validated by unique constraints at insert time
 * ({@code uq_bingo_answer_session_cell}, {@code uq_bingo_answer_session_player}) - if two
 * requests race past the pre-checks, exactly one insert succeeds and the other's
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
    private final PlayerEligibilityService eligibilityService;
    private final BingoChallengeService challengeService;

    public BingoAnswerService(BingoGameSessionRepository sessionRepository, BingoCellRepository cellRepository,
                               BingoPlayerAnswerRepository answerRepository, BingoResultRepository resultRepository,
                               PlayerRepository playerRepository, PlayerEligibilityService eligibilityService,
                               BingoChallengeService challengeService) {
        this.sessionRepository = sessionRepository;
        this.cellRepository = cellRepository;
        this.answerRepository = answerRepository;
        this.resultRepository = resultRepository;
        this.playerRepository = playerRepository;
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
        if (answerRepository.existsBySession_IdAndCell_Id(sessionId, cellId)) {
            throw new ConflictException("This cell has already been answered in this session");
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
        long answered = answerRepository.countBySession_Id(session.getId());
        long totalCells = cellRepository.countByChallenge_Id(session.getChallenge().getId());
        if (answered >= totalCells) {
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
