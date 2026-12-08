package com.afrifootball.datafoundation.mockdata.generator;

import java.time.LocalDate;

/**
 * Mutable, generator-internal row shapes. Intentionally simple (public fields, no
 * validation) - they only accumulate values before being written out as CSV rows; the
 * real validation lives in the database constraints and the service layer.
 */
final class GeneratedModel {

    private GeneratedModel() {
    }

    static final class GenPlayer {
        String code;
        String firstName;
        String lastName;
        String displayName;
        LocalDate dob;
        String dobConfidence = "EXACT";
        String gender = "MALE";
        String nationalityIso3;
        String secondaryNationalityIso3;
        String positionCode;
        String positionCategory;
        Integer heightCm;
        boolean retired;
        String verificationStatus;
        boolean nationalTeamRegular;
        boolean incompleteHistory;
        int activeFromSeasonIdx;
        int activeToSeasonIdx;
    }

    static final class Alias {
        String playerCode;
        String aliasName;
        String aliasType;
        String locale;
        boolean isPrimary;
    }

    static final class ClubSpell {
        String playerCode;
        String clubCode;
        String seasonName;
        LocalDate start;
        LocalDate end;
        String startConfidence;
        String endConfidence;
        String transferType;
        Integer shirtNumber;
        Integer appearances;
        Integer goals;
        Integer assists;
        boolean current;
        String verificationStatus;
    }

    static final class Participation {
        String playerCode;
        String competitionCode;
        String seasonName;
        String side;
        String clubCode;
        String countryIso3;
        Integer appearances;
        Integer goals;
        Integer assists;
        Integer minutesPlayed;
        String verificationStatus;
    }

    static final class Trophy {
        String playerCode;
        String competitionCode;
        String seasonName;
        String trophyType;
        String clubCode;
        String countryIso3;
        String awardName;
        LocalDate awardedDate;
        String verificationStatus;
    }

    static final class MatchRow {
        String competitionCode;
        String seasonName;
        String homeClubCode;
        String awayClubCode;
        LocalDate matchDate;
        String round;
        String venue;
        Integer homeScore;
        Integer awayScore;
        String status;
        String verificationStatus;
    }
}
