import { config } from './config';
import { createApp } from './server';
import { logger } from './utils/logger';

const app = createApp();

const server = app.listen(config.port, () => {
  logger.info(
    { port: config.port, apiGatewayBaseUrl: config.apiGatewayBaseUrl },
    'policy-context-service listening',
  );
});

const shutdown = (signal: string): void => {
  logger.info({ signal }, 'Shutting down');
  server.close(() => process.exit(0));
};

process.on('SIGTERM', () => shutdown('SIGTERM'));
process.on('SIGINT', () => shutdown('SIGINT'));
