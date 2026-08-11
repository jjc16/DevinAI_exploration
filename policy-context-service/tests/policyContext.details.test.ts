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

describe('GET /api/policy-context/:policyId', () => {
  it('returns full policy details for the add-vehicle flow', async () => {
    gateway()
      .get(`${UPSTREAM_PATH}/policies/AUTO-1001`)
      .reply(200, {
        policyId: 'AUTO-1001',
        status: 'active',
        vehicles: [{ vin: '1HGCM82633A004352', year: 2019 }],
        drivers: [{ driverId: 'D-1' }],
        futureUpstreamField: 'passed-through',
      });

    const response = await request(app)
      .get('/api/policy-context/AUTO-1001')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(200);
    expect(response.body.policy).toMatchObject({
      policyId: 'AUTO-1001',
      status: 'active',
      futureUpstreamField: 'passed-through',
    });
    expect(response.body.policy.vehicles).toHaveLength(1);
  });

  it('maps upstream 404 to 404 POLICY_NOT_FOUND', async () => {
    gateway()
      .get(`${UPSTREAM_PATH}/policies/AUTO-9999`)
      .reply(404, { error: 'policy AUTO-9999 missing for member 987654321' });

    const response = await request(app)
      .get('/api/policy-context/AUTO-9999')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(404);
    expect(response.body).toMatchObject({
      code: 'POLICY_NOT_FOUND',
      message: 'The requested policy could not be found.',
    });
    expect(response.body.retryable).toBeUndefined();
    expect(JSON.stringify(response.body)).not.toMatch(/987654321/);
  });

  it('maps an upstream timeout to 504 GATEWAY_TIMEOUT with retryable true', async () => {
    gateway()
      .get(`${UPSTREAM_PATH}/policies/AUTO-1001`)
      .delayConnection(1000)
      .reply(200, { policyId: 'AUTO-1001' });

    const response = await request(app)
      .get('/api/policy-context/AUTO-1001')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(504);
    expect(response.body).toMatchObject({
      code: 'GATEWAY_TIMEOUT',
      retryable: true,
    });
  });

  it('maps upstream 503 to 503 SERVICE_UNAVAILABLE with retryable true', async () => {
    gateway().get(`${UPSTREAM_PATH}/policies/AUTO-1001`).reply(503, 'upstream down');

    const response = await request(app)
      .get('/api/policy-context/AUTO-1001')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(503);
    expect(response.body).toMatchObject({
      code: 'SERVICE_UNAVAILABLE',
      retryable: true,
    });
  });

  it('rejects a malformed policyId with 400 BAD_REQUEST', async () => {
    const response = await request(app)
      .get('/api/policy-context/not%20a%20policy!')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(400);
    expect(response.body.code).toBe('BAD_REQUEST');
  });

  it('requires the Authorization header', async () => {
    const response = await request(app).get('/api/policy-context/AUTO-1001');

    expect(response.status).toBe(401);
    expect(response.body.code).toBe('UNAUTHORIZED');
  });
});
