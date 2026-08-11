import { NextFunction, Request, Response } from 'express';
import { randomUUID } from 'crypto';
import { logger } from '../utils/logger';

export const CORRELATION_HEADER = 'X-Correlation-Id';

declare global {
  // eslint-disable-next-line @typescript-eslint/no-namespace
  namespace Express {
    interface Request {
      correlationId: string;
    }
  }
}

export function correlation(req: Request, res: Response, next: NextFunction): void {
  const inbound = req.header(CORRELATION_HEADER);
  const correlationId = inbound && inbound.trim().length > 0 ? inbound.trim() : randomUUID();
  req.correlationId = correlationId;
  res.setHeader(CORRELATION_HEADER, correlationId);
  logger.info(
    { correlationId, method: req.method, path: req.path },
    'Inbound request received',
  );
  next();
}
