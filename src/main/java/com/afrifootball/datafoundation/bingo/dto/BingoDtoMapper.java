package com.afrifootball.datafoundation.bingo.dto;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.afrifootball.datafoundation.bingo.entity.BingoCell;
import com.afrifootball.datafoundation.bingo.entity.BingoChallenge;
import com.afrifootball.datafoundation.bingo.entity.BingoGameSession;
import com.afrifootball.datafoundation.bingo.entity.BingoPlayerAnswer;
import com.afrifootball.datafoundation.bingo.entity.BingoResult;
import com.afrifootball.datafoundation.entity.Player;
import com.afrifootball.datafoundation.entity.PlayerPosition;

/** Entity -> DTO mapping for Football Bingo - no JPA entity ever leaves the controller layer. */
public final class BingoDtoMapper {

    private BingoDtoMapper() {
    }

    public static BingoChallengeDto toChallengeDto(BingoChallenge challenge, List<BingoCell> cells,
                                                    BingoGameSession session, List<BingoPlayerAnswer> answers) {
        // Only correct answers populate a cell - a cell can have several incorrect attempts
        // (see V27), and toMap would throw on a duplicate cell_id key if those weren't filtered
        // out first. This is also what makes "answeredCount" mean "cells resolved", not
        // "attempts made".
        List<BingoPlayerAnswer> correctAnswers = answers.stream().filter(BingoPlayerAnswer::isCorrect).toList();
        Map<Long, BingoPlayerAnswer> answerByCellId = correctAnswers.stream()
                .collect(java.util.stream.Collectors.toMap(a -> a.getCell().getId(), Function.identity()));
        int totalCells = cells.size();
        int totalScore = answers.stream().mapToInt(BingoPlayerAnswer::getPointsAwarded).sum();

        List<BingoCellDto> cellDtos = cells.stream()
                .map(cell -> toCellDto(cell, answerByCellId.get(cell.getId())))
                .toList();

        return new BingoChallengeDto(
                challenge.getId(),
                challenge.getChallengeDate(),
                challenge.getExpiresAt(),
                challenge.getMinVerificationStatus().name(),
                session != null ? session.getId() : null,
                session != null ? session.getStatus().name() : null,
                totalScore,
                correctAnswers.size(),
                totalCells,
                cellDtos);
    }

    public static BingoCellDto toCellDto(BingoCell cell, BingoPlayerAnswer answer) {
        return new BingoCellDto(
                cell.getId(),
                cell.getRowIndex(),
                cell.getColIndex(),
                cell.getCategory().getCode().name(),
                cell.getDifficulty().name(),
                cell.getPoints(),
                cell.getPromptText(),
                entityCode(cell),
                entityName(cell),
                answer != null,
                answer != null ? answer.isCorrect() : null,
                answer != null ? answer.getPlayer().getId() : null,
                answer != null ? answer.getPlayer().getDisplayName() : null);
    }

    /** See {@link BingoCellDto}'s javadoc for what each category maps {@code entityCode} to. */
    private static String entityCode(BingoCell cell) {
        return switch (cell.getCategory().getCode()) {
            case NATIONALITY -> cell.getCountry().getIso3Code();
            case CLUB -> cell.getClub().getId().toString();
            case COMPETITION, TROPHY -> cell.getCompetition().getId().toString();
            case POSITION -> cell.getPlayerPosition().getCode();
        };
    }

    private static String entityName(BingoCell cell) {
        return switch (cell.getCategory().getCode()) {
            case NATIONALITY -> cell.getCountry().getName();
            case CLUB -> cell.getClub().getName();
            case COMPETITION, TROPHY -> cell.getCompetition().getName();
            case POSITION -> cell.getPlayerPosition().getName();
        };
    }

    public static BingoAnswerResultDto toAnswerResultDto(BingoPlayerAnswer answer, BingoGameSession session,
                                                          long answeredCount, int totalCells, int totalScore) {
        return new BingoAnswerResultDto(
                answer.getCell().getId(),
                answer.getPlayer().getId(),
                answer.isCorrect(),
                answer.getPointsAwarded(),
                session.getStatus().name(),
                totalScore,
                (int) answeredCount,
                totalCells);
    }

    public static CandidatePlayerDto toCandidatePlayerDto(Player player, int candidatesRemaining) {
        PlayerPosition position = player.getPrimaryPosition();
        return new CandidatePlayerDto(
                player.getId(),
                player.getDisplayName(),
                player.getNationality().getIso3Code(),
                player.getNationality().getName(),
                position != null ? position.getCode() : null,
                position != null ? position.getName() : null,
                candidatesRemaining);
    }

    public static BingoResultDto toResultDto(BingoResult result) {
        return new BingoResultDto(
                result.getSession().getId(),
                result.getChallenge().getChallengeDate(),
                result.getSession().getStatus().name(),
                result.getCorrectCount(),
                result.getTotalCells(),
                result.getTotalScore(),
                result.getCompletedAt(),
                result.getDurationSeconds());
    }
}
