/** Up to 2 initials from an entity's display name, e.g. "Al Ahly SC" -> "AA", "Striker" -> "S". */
export function initialsFromName(name: string): string {
  const words = name
    .split(/\s+/)
    .map((word) => word.replace(/[^\p{L}\p{N}]/gu, ''))
    .filter((word) => word.length > 0);
  if (words.length === 0) {
    return '?';
  }
  if (words.length === 1) {
    return words[0].slice(0, 2).toUpperCase();
  }
  return (words[0][0] + words[1][0]).toUpperCase();
}

/**
 * Deterministic hue (0-359) derived from a stable entity code - the same club/competition/
 * position always renders the same badge color, without maintaining a per-entity color table.
 */
export function hueFromCode(code: string): number {
  let hash = 0;
  for (let i = 0; i < code.length; i++) {
    hash = (hash * 31 + code.charCodeAt(i)) >>> 0;
  }
  return hash % 360;
}
