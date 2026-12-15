import { HttpErrorResponse } from '@angular/common/http';

export interface ApiErrorBody {
  message?: string;
  details?: string;
  timestamp?: string;
}

export interface ApiErrorOptions {
  status?: number;
  details?: string;
  timestamp?: string;
  original?: unknown;
}

export class ApiError extends Error {
  readonly status: number;
  readonly details?: string;
  readonly timestamp?: string;
  readonly original?: unknown;

  constructor(message: string, options: ApiErrorOptions = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = options.status ?? 0;
    this.details = options.details;
    this.timestamp = options.timestamp;
    this.original = options.original;
  }
}

export function isApiError(error: unknown): error is ApiError {
  return error instanceof ApiError;
}

export function parseApiErrorBody(body: unknown): ApiErrorBody {
  if (typeof body === 'string') {
    return body.trim() ? { message: body.trim() } : {};
  }

  if (!body || typeof body !== 'object') {
    return {};
  }

  const record = body as Record<string, unknown>;

  return {
    message: typeof record['message'] === 'string' ? record['message'] : undefined,
    details: typeof record['details'] === 'string' ? record['details'] : undefined,
    timestamp: typeof record['timestamp'] === 'string' ? record['timestamp'] : undefined,
  };
}

export function toApiError(error: unknown): ApiError {
  if (isApiError(error)) {
    return error;
  }

  if (error instanceof HttpErrorResponse) {
    const body = parseApiErrorBody(error.error);
    const message = body.message?.trim() || fallbackMessage(error.status);

    return new ApiError(message, {
      status: error.status,
      details: body.details,
      timestamp: body.timestamp,
      original: error,
    });
  }

  if (error instanceof Error) {
    return new ApiError(error.message || 'Erro inesperado.', { original: error });
  }

  return new ApiError('Erro inesperado.', { original: error });
}

/**
 * User-facing message that keeps the backend's actionable `details` visible
 * when the generic `message` alone would not explain the failure (for example
 * a category that is still in use).
 */
export function apiErrorMessage(error: unknown): string {
  const apiError = toApiError(error);
  const details = apiError.details?.trim();

  if (details && details !== apiError.message) {
    return `${apiError.message}: ${details}`;
  }

  return apiError.message;
}

function fallbackMessage(status: number): string {
  switch (status) {
    case 0:
      return 'Não foi possível conectar ao servidor. Verifique se o backend está em execução.';
    case 400:
      return 'Requisição inválida.';
    case 404:
      return 'Recurso não encontrado.';
    case 409:
      return 'Conflito ao processar a solicitação.';
    case 410:
      return 'A ação expirou. Refaça a solicitação.';
    default:
      return status >= 500
        ? 'Erro interno no servidor.'
        : 'Não foi possível concluir a solicitação.';
  }
}
