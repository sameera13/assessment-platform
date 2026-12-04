const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://127.0.0.1:8080";

export class ApiError extends Error {
  constructor(public readonly status: number, detail: string) {
    super(`API ${status}: ${detail}`);
    this.name = "ApiError";
  }
}

async function apiError(response: Response): Promise<ApiError> {
  let detail = response.statusText || "Request failed";
  const contentType = response.headers.get("content-type") ?? "";
  if (contentType.includes("json")) {
    try {
      const problem: unknown = await response.json();
      if (typeof problem === "object" && problem !== null) {
        const fields: Record<string, unknown> = Object.fromEntries(Object.entries(problem));
        for (const key of ["detail", "message", "title"]) {
          const value = fields[key];
          if (typeof value === "string" && value.trim()) {
            detail = value;
            break;
          }
        }
      }
    } catch (error) {
      if (!(error instanceof SyntaxError)) throw error;
    }
  }
  return new ApiError(response.status, detail);
}

function authHeaders(json = false): HeadersInit {
  const token = process.env.NEXT_PUBLIC_OPERATOR_TOKEN;
  return {
    ...(json ? { "Content-Type": "application/json" } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };
}

export async function apiGet<T>(path: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    cache: "no-store",
    headers: authHeaders(),
  });
  if (!response.ok) {
    throw await apiError(response);
  }
  return response.json() as Promise<T>;
}

export async function apiPost<T>(path: string, body: unknown): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: "POST",
    cache: "no-store",
    headers: authHeaders(true),
    body: JSON.stringify(body),
  });
  if (!response.ok) {
    throw await apiError(response);
  }
  return response.json() as Promise<T>;
}

export async function apiPatch<T>(path: string, body: unknown): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: "PATCH",
    cache: "no-store",
    headers: authHeaders(true),
    body: JSON.stringify(body),
  });
  if (!response.ok) {
    throw new Error(`API ${response.status}: ${response.statusText}`);
  }
  return response.json() as Promise<T>;
}

export async function apiDelete(path: string): Promise<void> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: "DELETE",
    cache: "no-store",
    headers: authHeaders(),
  });
  if (!response.ok) {
    throw new Error(`API ${response.status}: ${response.statusText}`);
  }
}

export { API_BASE_URL };
