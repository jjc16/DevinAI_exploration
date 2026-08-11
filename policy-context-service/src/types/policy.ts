/**
 * Lightweight, pass-through friendly policy shapes. Unknown fields from the
 * Auto Policy Service are preserved so the mobile client is not blocked by
 * upstream schema additions.
 */
export interface PolicySummary {
  policyId: string;
  status?: string;
  [key: string]: unknown;
}

export interface PolicyDetails {
  policyId: string;
  status?: string;
  vehicles?: unknown[];
  drivers?: unknown[];
  [key: string]: unknown;
}

export interface ActivePolicyContext {
  correlationId: string;
  policies: PolicySummary[];
}

export interface PolicyDetailsContext {
  correlationId: string;
  policy: PolicyDetails;
}

export function isPolicyLike(value: unknown): value is PolicySummary {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Record<string, unknown>;
  return typeof candidate.policyId === 'string' || typeof candidate.id === 'string';
}

/** Normalizes an upstream policy object so `policyId` is always populated. */
export function normalizePolicy<T extends Record<string, unknown>>(
  value: T,
): T & { policyId: string } {
  const policyId =
    typeof value.policyId === 'string'
      ? value.policyId
      : typeof value.id === 'string'
        ? value.id
        : '';
  return { ...value, policyId };
}
