package com.afrifootball.datafoundation.entity;

/**
 * Where a record sits in the data-confirmation pipeline. Independent from whether the
 * record is synthetic ({@code is_synthetic}) - see {@link ProvenanceAudit}.
 */
public enum VerificationStatus {
    MOCK,
    UNVERIFIED,
    VERIFIED
}
