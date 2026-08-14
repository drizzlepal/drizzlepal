// Transport contract for the API layer.
//
// The request functions in this package are transport-agnostic: the concrete
// runtime transport (token resolution, URL mapping, auth-expired handling) is
// injected by the app shell (composition root). The Next.js app wires its
// `serverFetch` (cookie session + gateway URL + login redirect) to this shape.

export interface ApiRequestOptions extends RequestInit {
  token?: string | null;
  timeoutMs?: number;
  /** Opt out of the app-level auth-expired handling (login/refresh/logout). */
  allowUnauthorized?: boolean;
}

export type ApiRequest = <T>(
  path: string,
  options?: ApiRequestOptions,
) => Promise<T>;
