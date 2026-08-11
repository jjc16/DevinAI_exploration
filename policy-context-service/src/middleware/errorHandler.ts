import { NextFunction, Request, Response } from 'express';
import { AppError, InternalError } from '../types/errors';
import { logger } from '../utils/logger';

export function notFoundHandler(req: Request, _res: Response, next: NextFunction): void {
  next(
    new AppError({
      status: 404,
      code: 'RESOURCE_NOT_FOUND',
      message: 'The requested resource could not be found.',
      type: 'https://errors.usaa.com/policy-context/resource-not-found',
    }),
  );
}

export function errorHandler(
  error: unknown,
  req: Request,
  res: Response,
  _next: NextFunction,
): void {
  const correlationId = req.correlationId ?? 'unknown';
  const appError = error instanceof AppError ? error : new InternalError();

  const logContext = {
    correlationId,
    code: appError.code,
    status: appError.status,
    upstreamStatus: appError.upstreamStatus,
    path: req.path,
  };
  if (appError.status >= 500) {
    logger.error(logContext, 'Request failed');
  } else {
    logger.warn(logContext, 'Request rejected');
  }

  res.status(appError.status).json(appError.toPayload(correlationId));
}
