/**
 * ISO 3166-1 alpha-3 -> alpha-2, scoped to CAF (African Football Confederation) member
 * countries - this is a CAF-focused platform (see backend `V20__reference_data_seed.sql`,
 * currently 10 seeded countries, all CAF). The `flag-icons` library keys its flags by alpha-2;
 * the backend's `BingoCellDto.entityCode` for NATIONALITY is alpha-3 (consistent with
 * `PlayerSummaryDto.nationalityIso3` elsewhere in the API) - this table is the one place that
 * translation happens. A code missing here falls back to a generated badge, never a crash.
 */
export const CAF_ISO3_TO_ISO2: Readonly<Record<string, string>> = {
  ALG: 'dz',
  DZA: 'dz',
  ANG: 'ao',
  AGO: 'ao',
  BEN: 'bj',
  BWA: 'bw',
  BFA: 'bf',
  BDI: 'bi',
  CMR: 'cm',
  CPV: 'cv',
  CTA: 'cf',
  CAF: 'cf',
  TCD: 'td',
  COM: 'km',
  COD: 'cd',
  CGO: 'cg',
  CIV: 'ci',
  DJI: 'dj',
  EGY: 'eg',
  GNQ: 'gq',
  ERI: 'er',
  SWZ: 'sz',
  ETH: 'et',
  GAB: 'ga',
  GMB: 'gm',
  GHA: 'gh',
  GIN: 'gn',
  GNB: 'gw',
  KEN: 'ke',
  LSO: 'ls',
  LBR: 'lr',
  LBY: 'ly',
  MDG: 'mg',
  MWI: 'mw',
  MLI: 'ml',
  MRT: 'mr',
  MUS: 'mu',
  MAR: 'ma',
  MOZ: 'mz',
  NAM: 'na',
  NER: 'ne',
  NGA: 'ng',
  RWA: 'rw',
  STP: 'st',
  SEN: 'sn',
  SYC: 'sc',
  SLE: 'sl',
  SOM: 'so',
  ZAF: 'za',
  SSD: 'ss',
  SDN: 'sd',
  TZA: 'tz',
  TGO: 'tg',
  TUN: 'tn',
  UGA: 'ug',
  ZMB: 'zm',
  ZWE: 'zw'
};

export function iso2FromIso3(iso3: string): string | null {
  return CAF_ISO3_TO_ISO2[iso3.toUpperCase()] ?? null;
}
