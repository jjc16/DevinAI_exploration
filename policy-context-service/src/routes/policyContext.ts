import { NextFunction, Request, Response, Router } from 'express';
import { z } from 'zod';
import {
  getActivePolicies,
  getPolicyDetails,
} from '../clients/autoPolicyServiceClient';
import { requireBearerAuth } from '../middleware/auth';
import { BadRequestError } from '../types/errors';

const policyIdSchema = z
  .string()
  .min(1)
  .max(64)
  .regex(/^[A-Za-z0-9-]+$/, 'policyId must be alphanumeric with dashes');

export const policyContextRouter = Router();

policyContextRouter.use(requireBearerAuth);

policyContextRouter.get(
  '/active',
  async (req: Request, res: Response, next: NextFunction) => {
    try {
      const policies = await getActivePolicies({
        authorization: req.authorization,
        correlationId: req.correlationId,
      });
      res.status(200).json({ correlationId: req.correlationId, policies });
    } catch (error) {
      next(error);
    }
  },
);

policyContextRouter.get(
  '/:policyId',
  async (req: Request, res: Response, next: NextFunction) => {
    const parsed = policyIdSchema.safeParse(req.params.policyId);
    if (!parsed.success) {
      next(new BadRequestError('A valid policyId is required.'));
      return;
    }

    try {
      const policy = await getPolicyDetails(parsed.data, {
        authorization: req.authorization,
        correlationId: req.correlationId,
      });
      res.status(200).json({ correlationId: req.correlationId, policy });
    } catch (error) {
      next(error);
    }
  },
);
