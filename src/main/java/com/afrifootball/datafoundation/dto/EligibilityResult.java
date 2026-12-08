package com.afrifootball.datafoundation.dto;

/** Explainable yes/no result - the reason is deliberately always populated, for game UIs/logs that want to show why. */
public record EligibilityResult(boolean eligible, String reason) {

    public static EligibilityResult eligible(String reason) {
        return new EligibilityResult(true, reason);
    }

    public static EligibilityResult ineligible(String reason) {
        return new EligibilityResult(false, reason);
    }
}
