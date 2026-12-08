package com.afrifootball.datafoundation.bingo.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.afrifootball.datafoundation.entity.VerificationStatus;

/**
 * Binds {@code app.bingo.*}. This is the "configurable at the domain/service level" knob
 * for the verification policy: the value here is resolved into each newly-generated
 * {@code BingoChallenge.minVerificationStatus} at creation time and then frozen on that row
 * - changing this property later affects only challenges generated after the change, never
 * rewrites history.
 */
@ConfigurationProperties(prefix = "app.bingo")
public class BingoProperties {

    /** Only players at or above this verification tier can be submitted as answers, by default. */
    private VerificationStatus defaultMinVerificationStatus = VerificationStatus.VERIFIED;

    /** How long a daily challenge accepts submissions for, from midnight UTC on its date. */
    private int challengeDurationHours = 24;

    public VerificationStatus getDefaultMinVerificationStatus() {
        return defaultMinVerificationStatus;
    }

    public void setDefaultMinVerificationStatus(VerificationStatus defaultMinVerificationStatus) {
        this.defaultMinVerificationStatus = defaultMinVerificationStatus;
    }

    public int getChallengeDurationHours() {
        return challengeDurationHours;
    }

    public void setChallengeDurationHours(int challengeDurationHours) {
        this.challengeDurationHours = challengeDurationHours;
    }
}
