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

describe('header forwarding to API Gateway', () => {
  it('forwards Authorization and inbound X-Correlation-Id verbatim', async () => {
    const correlationId = 'corr-1234-abcd';
    const scope = gateway()
      .matchHeader('Authorization', BEARER_TOKEN)
      .matchHeader('X-Correlation-Id', correlationId)
      .get(`${UPSTREAM_PATH}/policies`)
      .query({ status: 'active' })
      .reply(200, { policies: [] });

    const response = await request(app)
      .get('/api/policy-context/active')
      .set('Authorization', BEARER_TOKEN)
      .set('X-Correlation-Id', correlationId);

    expect(response.status).toBe(200);
    expect(response.body.correlationId).toBe(correlationId);
    expect(response.headers['x-correlation-id']).toBe(correlationId);
    expect(scope.isDone()).toBe(true);
  });

  it('generates a UUID v4 correlation id when none is supplied and forwards it', async () => {
    let forwarded: string | undefined;
    const scope = gateway()
      .get(`${UPSTREAM_PATH}/policies/AUTO-1001`)
      .reply(function () {
        forwarded = this.req.headers['x-correlation-id'] as string;
        return [200, { policyId: 'AUTO-1001' }];
      });

    const response = await request(app)
      .get('/api/policy-context/AUTO-1001')
      .set('Authorization', BEARER_TOKEN);

    expect(response.status).toBe(200);
    expect(scope.isDone()).toBe(true);
    expect(forwarded).toMatch(
      /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/,
    );
    expect(response.body.correlationId).toBe(forwarded);
  });

  it('calls the Auto Policy Service through the API Gateway base URL only', async () => {
    const scope = gateway()
      .get(`${UPSTREAM_PATH}/policies`)
      .query({ status: 'active' })
      .reply(200, { policies: [] });

    await request(app)
      .get('/api/policy-context/active')
      .set('Authorization', BEARER_TOKEN);

    expect(scope.isDone()).toBe(true);
  });
});
