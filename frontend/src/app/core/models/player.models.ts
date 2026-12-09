/** Mirrors `VerificationStatus` (backend entity enum) - ordinal order matters for policy comparisons. */
export type VerificationStatus = 'MOCK' | 'UNVERIFIED' | 'VERIFIED';

/** Mirrors `PlayerAutocompleteResultDto`. */
export interface PlayerAutocompleteResult {
  readonly id: number;
  readonly displayName: string;
  readonly nationalityIso3: string | null;
  readonly positionCode: string | null;
}

/** Mirrors `PlayerSummaryDto`. */
export interface PlayerSummary {
  readonly id: number;
  readonly firstName: string;
  readonly lastName: string;
  readonly displayName: string;
  readonly nationalityIso3: string | null;
  readonly nationalityName: string | null;
  readonly positionCode: string | null;
  readonly positionName: string | null;
  readonly retired: boolean;
  readonly synthetic: boolean;
  readonly verificationStatus: VerificationStatus;
}
