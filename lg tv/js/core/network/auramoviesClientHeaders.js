/* global __AURAMOVIES_APP_VERSION__ */

// Smart TV fetch cannot set User-Agent (browser forbidden header), so addon and
// plugin requests carry the same identity in a custom header instead.
export const AURAMOVIES_USER_AGENT = `AuramoviesTV/${
  typeof __AURAMOVIES_APP_VERSION__ !== "undefined" ? __AURAMOVIES_APP_VERSION__ : "0.0.0"
}`;

// A custom header triggers a CORS preflight. Remember origins that reject it so
// later requests skip the header instead of failing again.
const auramoviesHeaderUnsupportedOrigins = new Set();

function originOf(url) {
  try {
    return new URL(String(url || "")).origin;
  } catch (_) {
    return "";
  }
}

export function shouldSendAuramoviesUserAgentHeader(url) {
  const origin = originOf(url);
  return Boolean(origin) && !auramoviesHeaderUnsupportedOrigins.has(origin);
}

export function markAuramoviesUserAgentHeaderUnsupported(url) {
  const origin = originOf(url);
  if (origin) auramoviesHeaderUnsupportedOrigins.add(origin);
}

export function withAuramoviesUserAgentHeader(headers = {}) {
  return { ...headers, "X-User-Agent": AURAMOVIES_USER_AGENT };
}

export async function withAuramoviesUserAgentFallback(url, headers, request) {
  const baseHeaders = headers || {};
  if (!shouldSendAuramoviesUserAgentHeader(url)) return request(baseHeaders);
  try {
    return await request(withAuramoviesUserAgentHeader(baseHeaders));
  } catch (error) {
    if (!(error instanceof TypeError)) throw error;
    markAuramoviesUserAgentHeaderUnsupported(url);
    return request(baseHeaders);
  }
}
