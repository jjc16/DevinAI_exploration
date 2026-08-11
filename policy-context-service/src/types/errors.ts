export interface ErrorPayload {
  type: string;
  code: string;
  message: string;
  correlationId: string;
  retryable?: boolean;
}

export class AppError extends Error {
  readonly status: number;
  readonly code: string;
  readonly type: string;
  readonly retryable: boolean;
  readonly upstreamStatus?: number;

  constructor(params: {
    status: number;
    code: string;
    message: string;
    type?: string;
    retryable?: boolean;
    upstreamStatus?: number;
  }) {
    super(params.message);
    this.name = new.target.name;
    this.status = params.status;
    this.code = params.code;
    this.type = params.type ?? 'about:blank';
    this.retryable = params.retryable ?? false;
    this.upstreamStatus = params.upstreamStatus;
  }

  toPayload(correlationId: string): ErrorPayload {
    const payload: ErrorPayload = {
      type: this.type,
      code: this.code,
      message: this.message,
      correlationId,
    };
    if (this.retryable) {
      payload.retryable = true;
    }
    return payload;
  }
}

export class BadRequestError extends AppError {
  constructor(message = 'The request was invalid.') {
    super({
      status: 400,
      code: 'BAD_REQUEST',
      message,
      type: 'https://errors.usaa.com/policy-context/bad-request',
    });
  }
}

export class UnauthorizedError extends AppError {
  constructor(message = 'Authentication required') {
    super({
      status: 401,
      code: 'UNAUTHORIZED',
      message,
      type: 'https://errors.usaa.com/policy-context/unauthorized',
    });
  }
}

export class ForbiddenError extends AppError {
  constructor(message = 'You are not authorized to access this policy.') {
    super({
      status: 403,
      code: 'FORBIDDEN',
      message,
      type: 'https://errors.usaa.com/policy-context/forbidden',
    });
  }
}

export class NotFoundError extends AppError {
  constructor(message = 'The requested policy could not be found.') {
    super({
      status: 404,
      code: 'POLICY_NOT_FOUND',
      message,
      type: 'https://errors.usaa.com/policy-context/policy-not-found',
    });
  }
}

export class UpstreamError extends AppError {
  constructor(
    message = 'The policy service is temporarily unavailable. Please try again.',
    upstreamStatus?: number,
  ) {
    super({
      status: 503,
      code: 'SERVICE_UNAVAILABLE',
      message,
      type: 'https://errors.usaa.com/policy-context/service-unavailable',
      retryable: true,
      upstreamStatus,
    });
  }
}

export class TimeoutError extends AppError {
  constructor(message = 'The policy service did not respond in time. Please try again.') {
    super({
      status: 504,
      code: 'GATEWAY_TIMEOUT',
      message,
      type: 'https://errors.usaa.com/policy-context/gateway-timeout',
      retryable: true,
    });
  }
}

export class BadUpstreamResponseError extends AppError {
  constructor(
    message = 'The policy service returned an unexpected response.',
    upstreamStatus?: number,
  ) {
    super({
      status: 502,
      code: 'BAD_UPSTREAM_RESPONSE',
      message,
      type: 'https://errors.usaa.com/policy-context/bad-upstream-response',
      upstreamStatus,
    });
  }
}

export class InternalError extends AppError {
  constructor(message = 'An unexpected error occurred. Please try again.') {
    super({
      status: 500,
      code: 'INTERNAL_ERROR',
      message,
      type: 'https://errors.usaa.com/policy-context/internal-error',
    });
  }
}
