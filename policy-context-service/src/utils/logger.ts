import pino from 'pino';
import { config } from '../config';

export const logger = pino({
  level: config.logLevel,
  base: { service: 'policy-context-service' },
  redact: {
    paths: [
      'req.headers.authorization',
      'req.headers.Authorization',
      'headers.authorization',
      'headers.Authorization',
      'authorization',
      'Authorization',
      'token',
      'accessToken',
    ],
    censor: '[REDACTED]',
  },
});

export type Logger = typeof logger;
