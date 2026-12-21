export const API_PREFIX = "/api";

export function apiFetch(path, options) {
  return fetch(`${API_PREFIX}${path}`, options);
}
