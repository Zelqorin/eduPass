import type { ApiErrorShape } from "@/types/api";
import {
  beginServerRequest,
  endServerRequest,
  SERVER_REQUEST_TIMEOUT_MS,
} from "@/lib/server-wakeup";

const RAW_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8000/api/v1";

export const API_BASE_URL = RAW_BASE_URL.replace(/\/+$/, "");

const TOKEN_STORAGE_KEY = "edupass_access_token";

export function getStoredToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_STORAGE_KEY);
  } catch {
    return null;
  }
}

export function setStoredToken(token: string | null): void {
  try {
    if (token) {
      localStorage.setItem(TOKEN_STORAGE_KEY, token);
    } else {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
    }
  } catch {
    // Ignore storage errors (e.g. private browsing restrictions).
  }
}

export class ApiError extends Error {
  status: number;
  payload: unknown;

  constructor(message: string, status: number, payload: unknown = null) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.payload = payload;
  }
}

function extractErrorMessage(payload: unknown, status: number): string {
  if (payload && typeof payload === "object") {
    const shape = payload as ApiErrorShape;
    if (typeof shape.detail === "string" && shape.detail.trim()) {
      return shape.detail;
    }
    if (Array.isArray(shape.detail) && shape.detail.length > 0) {
      const messages = shape.detail
        .map((item) => item.msg)
        .filter((msg): msg is string => Boolean(msg));
      if (messages.length > 0) return messages.join("; ");
    }
    if (typeof shape.message === "string" && shape.message.trim()) {
      return shape.message;
    }
  }
  if (status === 401) return "Your session has expired. Please sign in again.";
  if (status === 403) return "You do not have permission to perform this action.";
  if (status === 404) return "Requested backend endpoint was not found.";
  if (status >= 500) return "The EduPass backend returned a server error.";
  return `Request failed with status ${status}.`;
}

export type UnauthorizedHandler = () => void;
let onUnauthorized: UnauthorizedHandler | null = null;

export function setUnauthorizedHandler(handler: UnauthorizedHandler | null): void {
  onUnauthorized = handler;
}

export interface RequestOptions extends Omit<RequestInit, "body"> {
  body?: unknown;
  skipAuth?: boolean;
}

/**
 * Typed HTTP client bound strictly to the shared FastAPI backend (`VITE_API_BASE_URL`).
 * Never exposes Supabase service-role keys or falls back to mock data.
 */
export async function apiRequest<T>(
  path: string,
  options: RequestOptions = {}
): Promise<T> {
  const {
    body,
    skipAuth = false,
    headers: customHeaders,
    signal: externalSignal,
    ...rest
  } = options;
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  const url = `${API_BASE_URL}${normalizedPath}`;

  const headers = new Headers(customHeaders);
  if (body !== undefined && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  if (!skipAuth) {
    const token = getStoredToken();
    if (token) {
      headers.set("Authorization", `Bearer ${token}`);
    }
  }

  const controller = new AbortController();
  let didTimeout = false;
  const onExternalAbort = () => controller.abort();

  if (externalSignal) {
    if (externalSignal.aborted) {
      controller.abort();
    } else {
      externalSignal.addEventListener("abort", onExternalAbort, { once: true });
    }
  }

  const timeoutId = setTimeout(() => {
    didTimeout = true;
    controller.abort();
  }, SERVER_REQUEST_TIMEOUT_MS);

  beginServerRequest();
  let response: Response;
  try {
    response = await fetch(url, {
      ...rest,
      headers,
      signal: controller.signal,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch (err) {
    if (didTimeout) {
      throw new ApiError(
        "The request timed out while waiting for the EduPass backend to wake up. Please try again.",
        0
      );
    }
    const detail =
      err instanceof Error && err.message ? err.message : "Network error";
    throw new ApiError(
      `Unable to reach the EduPass backend at ${API_BASE_URL}. (${detail})`,
      0
    );
  } finally {
    clearTimeout(timeoutId);
    if (externalSignal) {
      externalSignal.removeEventListener("abort", onExternalAbort);
    }
    endServerRequest();
  }

  const contentType = response.headers.get("content-type") ?? "";
  const isJson = contentType.includes("application/json");
  const payload = isJson ? await response.json().catch(() => null) : null;

  if (!response.ok) {
    if (response.status === 401 && !skipAuth && onUnauthorized) {
      onUnauthorized();
    }
    throw new ApiError(
      extractErrorMessage(payload, response.status),
      response.status,
      payload
    );
  }

  return payload as T;
}
