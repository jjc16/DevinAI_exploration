import http from 'http';
import https from 'https';
import axios, { AxiosError, AxiosInstance, AxiosResponse } from 'axios';
import { config } from '../config';
import { logger } from '../utils/logger';
import {
  BadUpstreamResponseError,
  ForbiddenError,
  NotFoundError,
  TimeoutError,
  UnauthorizedError,
  UpstreamError,
} from '../types/errors';
import {
  PolicyDetails,
  PolicySummary,
  isPolicyLike,
  normalizePolicy,
} from '../types/policy';

export interface UpstreamRequestContext {
  authorization: string;
  correlationId: string;
}

const TIMEOUT_CODES = new Set(['ECONNABORTED', 'ETIMEDOUT', 'ERR_CANCELED']);
const RETRYABLE_NETWORK_CODES = new Set([
  'ECONNRESET',
  'ECONNREFUSED',
  'EAI_AGAIN',
  'ENOTFOUND',
  'EPIPE',
]);

let client: AxiosInstance | undefined;

function getClient(): AxiosInstance {
  if (!client) {
    client = axios.create({
      baseURL: `${config.apiGatewayBaseUrl}${config.autoPolicyServiceBasePath}`,
      timeout: config.requestTimeoutMs,
      httpAgent: new http.Agent({ keepAlive: true }),
      httpsAgent: new https.Agent({ keepAlive: true }),
      // Never throw on status; mapping is handled explicitly below.
      validateStatus: () => true,
    });
  }
  return client;
}

/** Test seam: drops the memoized Axios instance so config changes take effect. */
export function resetClient(): void {
  client = undefined;
}

function headersFor(ctx: UpstreamRequestContext): Record<string, string> {
  return {
    Authorization: ctx.authorization,
    'X-Correlation-Id': ctx.correlationId,
    Accept: 'application/json',
  };
}

function mapNetworkError(error: unknown, correlationId: string): never {
  const axiosError = error as AxiosError;
  const code = axiosError?.code ?? '';
  if (TIMEOUT_CODES.has(code) || /timeout/i.test(axiosError?.message ?? '')) {
    logger.error({ correlationId, upstreamErrorCode: code }, 'Auto Policy Service timed out');
    throw new TimeoutError();
  }
  logger.error(
    { correlationId, upstreamErrorCode: code },
    'Auto Policy Service network failure',
  );
  throw new UpstreamError();
}

function mapStatusError(status: number, correlationId: string, path: string): never {
  if (status === 401) {
    logger.warn({ correlationId, upstreamStatus: status, path }, 'Upstream rejected credentials');
    throw new UnauthorizedError('Authentication required');
  }
  if (status === 403) {
    logger.warn({ correlationId, upstreamStatus: status, path }, 'Upstream denied access');
    throw new ForbiddenError();
  }
  if (status === 404) {
    logger.warn({ correlationId, upstreamStatus: status, path }, 'Policy not found upstream');
    throw new NotFoundError();
  }
  if (status >= 500) {
    logger.error({ correlationId, upstreamStatus: status, path }, 'Upstream server error');
    throw new UpstreamError(undefined, status);
  }
  logger.warn({ correlationId, upstreamStatus: status, path }, 'Unexpected upstream status');
  throw new BadUpstreamResponseError(undefined, status);
}

async function get<T>(
  path: string,
  ctx: UpstreamRequestContext,
  params?: Record<string, string>,
): Promise<T> {
  const attempt = async () =>
    getClient().get<T>(path, { headers: headersFor(ctx), params });

  let response: AxiosResponse<T>;
  try {
    response = await attempt();
  } catch (error) {
    const code = (error as AxiosError)?.code ?? '';
    if (RETRYABLE_NETWORK_CODES.has(code)) {
      logger.warn({ correlationId: ctx.correlationId, upstreamErrorCode: code }, 'Retrying GET');
      try {
        response = await attempt();
      } catch (retryError) {
        mapNetworkError(retryError, ctx.correlationId);
      }
    } else {
      mapNetworkError(error, ctx.correlationId);
    }
  }

  if (response.status < 200 || response.status >= 300) {
    mapStatusError(response.status, ctx.correlationId, path);
  }

  logger.info(
    { correlationId: ctx.correlationId, upstreamStatus: response.status, path },
    'Auto Policy Service call succeeded',
  );
  return response.data;
}

function extractPolicyArray(data: unknown): unknown[] {
  if (Array.isArray(data)) {
    return data;
  }
  if (typeof data === 'object' && data !== null) {
    const record = data as Record<string, unknown>;
    for (const key of ['policies', 'data', 'items']) {
      if (Array.isArray(record[key])) {
        return record[key] as unknown[];
      }
    }
  }
  throw new BadUpstreamResponseError();
}

export async function getActivePolicies(
  ctx: UpstreamRequestContext,
): Promise<PolicySummary[]> {
  const data = await get<unknown>('/policies', ctx, { status: 'active' });
  return extractPolicyArray(data)
    .filter(isPolicyLike)
    .map((policy) => normalizePolicy(policy as Record<string, unknown>)) as PolicySummary[];
}

export async function getPolicyDetails(
  policyId: string,
  ctx: UpstreamRequestContext,
): Promise<PolicyDetails> {
  const data = await get<unknown>(`/policies/${encodeURIComponent(policyId)}`, ctx);
  if (!isPolicyLike(data)) {
    logger.error({ correlationId: ctx.correlationId }, 'Upstream policy payload malformed');
    throw new BadUpstreamResponseError();
  }
  return normalizePolicy(data as Record<string, unknown>) as PolicyDetails;
}
