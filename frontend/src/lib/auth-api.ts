type CsrfResponse = {
  token: string;
  headerName: string;
  parameterName: string;
};

export class AuthApiError extends Error {
  constructor(readonly status: number) {
    super(`Authentication API returned ${status}`);
  }
}

export async function postAuth(path: string, body: unknown): Promise<void> {
  const csrfResponse = await fetch("/api/v1/auth/csrf", { credentials: "include" });
  if (!csrfResponse.ok) {
    throw new AuthApiError(csrfResponse.status);
  }
  const csrf = await csrfResponse.json() as CsrfResponse;
  const response = await fetch(path, {
    method: "POST",
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify(body),
  });
  if (!response.ok) {
    throw new AuthApiError(response.status);
  }
}
