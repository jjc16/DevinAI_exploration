import { z } from 'zod';

const envSchema = z.object({
  API_GATEWAY_BASE_URL: z.string().url().default('http://localhost:8080'),
  AUTO_POLICY_SERVICE_BASE_PATH: z.string().default('/auto-policy-service'),
  REQUEST_TIMEOUT_MS: z.coerce.number().int().positive().default(8000),
  PORT: z.coerce.number().int().positive().default(3000),
  LOG_LEVEL: z
    .enum(['fatal', 'error', 'warn', 'info', 'debug', 'trace', 'silent'])
    .default('info'),
});

export type Config = {
  apiGatewayBaseUrl: string;
  autoPolicyServiceBasePath: string;
  requestTimeoutMs: number;
  port: number;
  logLevel: string;
};

const stripTrailingSlash = (value: string): string => value.replace(/\/+$/, '');
const ensureLeadingSlash = (value: string): string =>
  value.startsWith('/') ? value : `/${value}`;

export function loadConfig(env: NodeJS.ProcessEnv = process.env): Config {
  const parsed = envSchema.parse(env);
  return {
    apiGatewayBaseUrl: stripTrailingSlash(parsed.API_GATEWAY_BASE_URL),
    autoPolicyServiceBasePath: stripTrailingSlash(
      ensureLeadingSlash(parsed.AUTO_POLICY_SERVICE_BASE_PATH),
    ),
    requestTimeoutMs: parsed.REQUEST_TIMEOUT_MS,
    port: parsed.PORT,
    logLevel: parsed.LOG_LEVEL,
  };
}

export const config = loadConfig();
