import { NextFunction, Request, Response } from 'express';
import { UnauthorizedError } from '../types/errors';

const BEARER_PATTERN = /^Bearer\s+([A-Za-z0-9-_.=]+)$/;

declare global {
  // eslint-disable-next-line @typescript-eslint/no-namespace
  namespace Express {
    interface Request {
      authorization: string;
    }
  }
}

/**
 * Presence/shape check only. Full JWT verification is enforced upstream by the
 * API Gateway; this service never decodes signatures or trusts claims.
 */
export function requireBearerAuth(req: Request, _res: Response, next: NextFunction): void {
  const header = req.header('Authorization');
  if (!header || header.trim().length === 0) {
    next(new UnauthorizedError('Authentication required'));
    return;
  }

  const match = BEARER_PATTERN.exec(header.trim());
  if (!match) {
    next(new UnauthorizedError('Authentication required'));
    return;
  }

  const token = match[1];
  // A well-formed JWT is three dot-delimited segments; we do not verify it.
  if (token.split('.').length !== 3) {
    next(new UnauthorizedError('Authentication required'));
    return;
  }

  req.authorization = header.trim();
  next();
}
