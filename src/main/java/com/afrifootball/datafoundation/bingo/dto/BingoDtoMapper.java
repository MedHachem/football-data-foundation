package com.afrifootball.datafoundation.bingo.dto;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.afrifootball.datafoundation.bingo.entity.BingoCell;
import com.afrifootball.datafoundation.bingo.entity.BingoChallenge;
import com.afrifootball.datafoundation.bingo.entity.BingoGameSession;
import com.afrifootball.datafoundation.bingo.entity.BingoPlayerAnswer;
import com.afrifootball.datafoundation.bingo.entity.BingoResult;

/** Entity -> DTO mapping for Football Bingo - no JPA entity ever leaves the controller layer. */
public final class BingoDtoMapper {

    private BingoDtoMapper() {
    }

    public static BingoChallengeDto toChallengeDto(BingoChallenge challenge, List<BingoCell> cells,
                                                    BingoGameSession session, List<BingoPlayerAnswer> answers) {
        Map<Long, BingoPlayerAnswer> answerByCellId = answers.stream()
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
                answers.size(),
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
                answer != null,
                answer != null ? answer.isCorrect() : null,
                answer != null ? answer.getPlayer().getId() : null,
                answer != null ? answer.getPlayer().getDisplayName() : null);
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

    public static BingoResultDto toResultDto(BingoResult result) {
        return new BingoResultDto(
                result.getSession().getId(),
                result.getChallenge().getChallengeDate(),
                result.getCorrectCount(),
                result.getTotalCells(),
                result.getTotalScore(),
                result.getCompletedAt(),
                result.getDurationSeconds());
    }
}
