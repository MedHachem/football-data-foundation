-- Player-first flow gameplay change: an incorrect guess no longer permanently locks a cell.
-- The backend proposes one candidate player at a time (see BingoAnswerService.getCandidatePlayer)
-- and the participant picks which cell to try them on - guessing wrong on cell X doesn't mean
-- no future candidate could ever correctly fill X, so the cell must stay open for a later
-- attempt. Only a CORRECT answer is final.
--
-- uq_bingo_answer_session_cell (V25) enforced "one answer per cell, period" - that's now
-- replaced with a PARTIAL unique index that only applies to correct rows: any number of
-- incorrect attempts can exist for a (session, cell) pair, but at most one correct one.
-- uq_bingo_answer_session_player is untouched - a given player is still usable at most once
-- per grid regardless of whether that attempt was right or wrong (see BingoAnswerService's
-- class javadoc for why: a candidate is "spent" either way once tried).
ALTER TABLE bingo_player_answer DROP CONSTRAINT uq_bingo_answer_session_cell;

CREATE UNIQUE INDEX uq_bingo_answer_session_cell_correct ON bingo_player_answer (session_id, cell_id)
    WHERE is_correct;
