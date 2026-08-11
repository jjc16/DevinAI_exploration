import request from 'supertest';
import { createApp } from '../src/server';
import {
  BEARER_TOKEN,
  UPSTREAM_PATH,
  afterAllNock,
  afterEachNock,
  beforeAllNock,
  gateway,
} from './helpers';

const app = createApp();

beforeAll(beforeAllNock);
afterEach(afterEachNock);
afterAll(afterAllNock);

describe('GET /api/policy-context/active', () => {
  it('returns active policies retrieved from the Auto Policy Service', async () => {
    gateway()
      .get(`${UPSTREAM_PATH}/policies`)
      .query({ status: 'active' })
      .reply(200, {
        policies: [
          { policyId: 'AUTO-1001', status: 'active', productLine: 'auto' },
          { policyId: 'AUTO-1002', status: 'active', productLine: 'auto' },
        ],
      });

    const response = await request(app)
      .get('/api/policy-context/active')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(200);
    expect(response.body.policies).toHaveLength(2);
    expect(response.body.policies[0]).toMatchObject({
      policyId: 'AUTO-1001',
      status: 'active',
      productLine: 'auto',
    });
    expect(response.body.correlationId).toEqual(expect.any(String));
    expect(response.headers['x-correlation-id']).toBe(response.body.correlationId);
  });

  it('accepts a bare array payload from upstream', async () => {
    gateway()
      .get(`${UPSTREAM_PATH}/policies`)
      .query({ status: 'active' })
      .reply(200, [{ id: 'AUTO-2001', status: 'active' }]);

    const response = await request(app)
      .get('/api/policy-context/active')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(200);
    expect(response.body.policies[0].policyId).toBe('AUTO-2001');
  });

  it('returns 401 UNAUTHORIZED when the Authorization header is missing', async () => {
    const response = await request(app).get('/api/policy-context/active');

    expect(response.status).toBe(401);
    expect(response.body).toMatchObject({
      code: 'UNAUTHORIZED',
      message: 'Authentication required',
    });
    expect(response.body.correlationId).toEqual(expect.any(String));
  });

  it('returns 401 when the Authorization header is malformed', async () => {
    const response = await request(app)
      .get('/api/policy-context/active')
      .set('Authorization', 'Basic dXNlcjpwYXNz');

    expect(response.status).toBe(401);
    expect(response.body.code).toBe('UNAUTHORIZED');
  });

  it('maps upstream 5xx to 503 SERVICE_UNAVAILABLE with retryable true', async () => {
    gateway()
      .get(`${UPSTREAM_PATH}/policies`)
      .query({ status: 'active' })
      .reply(500, { error: 'ORA-00942 table or view does not exist' });

    const response = await request(app)
      .get('/api/policy-context/active')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(503);
    expect(response.body).toMatchObject({
      code: 'SERVICE_UNAVAILABLE',
      retryable: true,
    });
    expect(JSON.stringify(response.body)).not.toMatch(/ORA-00942/);
  });

  it('maps upstream 403 to sanitized 403 FORBIDDEN', async () => {
    gateway()
      .get(`${UPSTREAM_PATH}/policies`)
      .query({ status: 'active' })
      .reply(403, { detail: 'principal 12345 not entitled' });

    const response = await request(app)
      .get('/api/policy-context/active')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(403);
    expect(response.body.code).toBe('FORBIDDEN');
    expect(JSON.stringify(response.body)).not.toMatch(/12345/);
  });

  it('maps a non-conforming upstream payload to 502 BAD_UPSTREAM_RESPONSE', async () => {
    gateway()
      .get(`${UPSTREAM_PATH}/policies`)
      .query({ status: 'active' })
      .reply(200, { unexpected: 'shape' });

    const response = await request(app)
      .get('/api/policy-context/active')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(502);
    expect(response.body.code).toBe('BAD_UPSTREAM_RESPONSE');
  });
});
