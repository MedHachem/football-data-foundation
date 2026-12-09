package com.afrifootball.datafoundation.bingo.web;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.afrifootball.datafoundation.bingo.dto.BingoAnswerResultDto;
import com.afrifootball.datafoundation.bingo.dto.BingoChallengeDto;
import com.afrifootball.datafoundation.bingo.dto.BingoDtoMapper;
import com.afrifootball.datafoundation.bingo.dto.BingoResultDto;
import com.afrifootball.datafoundation.bingo.dto.CandidatePlayerDto;
import com.afrifootball.datafoundation.bingo.dto.SubmitAnswerRequest;
import com.afrifootball.datafoundation.bingo.entity.BingoCell;
import com.afrifootball.datafoundation.bingo.entity.BingoChallenge;
import com.afrifootball.datafoundation.bingo.entity.BingoGameSession;
import com.afrifootball.datafoundation.bingo.entity.BingoPlayerAnswer;
import com.afrifootball.datafoundation.bingo.service.BingoAnswerService;
import com.afrifootball.datafoundation.bingo.service.BingoChallengeService;
import com.afrifootball.datafoundation.web.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/**
 * Football Bingo: the first game built on the data foundation. Every rule decision
 * (correctness, eligibility, scoring, expiry) is made in {@link BingoChallengeService} /
 * {@link BingoAnswerService} - this controller only translates HTTP in and out, same as
 * every other controller in this API (see {@code PlayerController}, {@code CompetitionController}).
 */
@RestController
@RequestMapping("/api/v1/bingo")
@Validated
@Tag(name = "Bingo")
public class BingoController {

    private final BingoChallengeService challengeService;
    private final BingoAnswerService answerService;

    public BingoController(BingoChallengeService challengeService, BingoAnswerService answerService) {
        this.challengeService = challengeService;
        this.answerService = answerService;
    }

    @Operation(summary = "Get today's challenge", description =
            "If participantId is supplied, a session is created (or resumed) for that participant and the "
            + "response includes their current progress. If omitted, returns just the puzzle, unattached to any session.")
    @GetMapping("/today")
    public BingoChallengeDto today(@RequestParam(required = false) UUID participantId) {
        BingoChallenge challenge = challengeService.getOrCreateTodaysChallenge();
        List<BingoCell> cells = challengeService.getCells(challenge.getId());

        if (participantId == null) {
            return BingoDtoMapper.toChallengeDto(challenge, cells, null, List.of());
        }
        BingoGameSession session = answerService.getOrCreateSession(challenge.getId(), participantId);
        List<BingoPlayerAnswer> answers = answerService.getAnswers(session.getId(), participantId);
        return BingoDtoMapper.toChallengeDto(challenge, cells, session, answers);
    }

    @Operation(summary = "Submit an answer for a cell")
    @PostMapping("/sessions/{sessionId}/answers")
    public BingoAnswerResultDto submitAnswer(@PathVariable @Positive Long sessionId,
                                              @Valid @RequestBody SubmitAnswerRequest request) {
        BingoPlayerAnswer answer = answerService.submitAnswer(sessionId, request.participantId(), request.cellId(),
                request.playerId());
        BingoGameSession session = answer.getSession();
        List<BingoPlayerAnswer> answers = answerService.getAnswers(sessionId, request.participantId());
        int totalCells = challengeService.getCells(session.getChallenge().getId()).size();
        int totalScore = answers.stream().mapToInt(BingoPlayerAnswer::getPointsAwarded).sum();
        long answeredCount = answers.stream().filter(BingoPlayerAnswer::isCorrect).count();
        return BingoDtoMapper.toAnswerResultDto(answer, session, answeredCount, totalCells, totalScore);
    }

    @Operation(summary = "Get a candidate player to place", description =
            "Returns one randomly-picked player known to satisfy at least one of this session's still-unanswered "
            + "cells - which cell is never disclosed, that's for the participant to work out by picking one. "
            + "404 if no eligible candidate remains (every matching player already used).")
    @GetMapping("/sessions/{sessionId}/candidate-player")
    public CandidatePlayerDto candidatePlayer(@PathVariable @Positive Long sessionId, @RequestParam UUID participantId) {
        return answerService.getCandidatePlayer(sessionId, participantId);
    }

    @Operation(summary = "Get current progress for a session")
    @GetMapping("/sessions/{sessionId}/progress")
    public BingoChallengeDto progress(@PathVariable @Positive Long sessionId, @RequestParam UUID participantId) {
        BingoGameSession session = answerService.getProgress(sessionId, participantId);
        List<BingoCell> cells = challengeService.getCells(session.getChallenge().getId());
        List<BingoPlayerAnswer> answers = answerService.getAnswers(sessionId, participantId);
        return BingoDtoMapper.toChallengeDto(session.getChallenge(), cells, session, answers);
    }

    @Operation(summary = "Get the final result for a finished session")
    @GetMapping("/sessions/{sessionId}/result")
    public BingoResultDto result(@PathVariable @Positive Long sessionId, @RequestParam UUID participantId) {
        return BingoDtoMapper.toResultDto(answerService.getResult(sessionId, participantId));
    }

    @Operation(summary = "Get a participant's past Bingo results", description =
            "Page size is capped at " + PageResponse.MAX_PAGE_SIZE + ".")
    @GetMapping("/history")
    public PageResponse<BingoResultDto> history(@RequestParam UUID participantId,
                                                 @PageableDefault(size = 20) Pageable pageable) {
        Pageable capped = PageResponse.capPageSize(pageable);
        return PageResponse.from(answerService.getHistory(participantId, capped).map(BingoDtoMapper::toResultDto));
    }
}
