import express, { Express } from 'express';
import { correlation } from './middleware/correlation';
import { errorHandler, notFoundHandler } from './middleware/errorHandler';
import { policyContextRouter } from './routes/policyContext';

export function createApp(): Express {
  const app = express();
  app.disable('x-powered-by');
  app.use(express.json({ limit: '32kb' }));
  app.use(correlation);

  app.get('/healthz', (_req, res) => {
    res.status(200).json({ status: 'ok' });
  });

  app.use('/api/policy-context', policyContextRouter);

  app.use(notFoundHandler);
  app.use(errorHandler);

  return app;
}
