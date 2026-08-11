import nock from 'nock';

export const GATEWAY_BASE_URL = 'http://api-gateway.test';
export const UPSTREAM_PATH = '/auto-policy-service';

/** Structurally valid, non-sensitive fake JWT (three segments, unsigned). */
export const BEARER_TOKEN =
  'Bearer eyJhbGciOiJub25lIn0.eyJzdWIiOiJ0ZXN0LXByaW5jaXBhbCJ9.signature';

export function gateway(): nock.Scope {
  return nock(GATEWAY_BASE_URL);
}

export function beforeAllNock(): void {
  nock.disableNetConnect();
  nock.enableNetConnect('127.0.0.1');
}

export function afterEachNock(): void {
  nock.cleanAll();
}

export function afterAllNock(): void {
  nock.enableNetConnect();
}
