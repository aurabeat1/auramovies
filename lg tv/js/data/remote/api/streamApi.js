import { httpRequest } from "../../../core/network/httpClient.js";
import { withAuramoviesUserAgentFallback } from "../../../core/network/auramoviesClientHeaders.js";

export const StreamApi = {
  async getStreams(url, options = {}) {
    return withAuramoviesUserAgentFallback(url, options.headers, (headers) =>
      httpRequest(url, {
        ...options,
        headers,
        includeSessionAuth: false
      })
    );
  }
};
