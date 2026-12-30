import { post } from "./client";
import type { OptimizationRequest, OptimizationResultDto } from "./types";

export const runOptimization = (request: OptimizationRequest) =>
  post<OptimizationResultDto>("/api/manager/optimization", request);

export const applyOptimization = (runId: number) =>
  post<OptimizationResultDto>(`/api/manager/optimization/${runId}/apply`);
