import test from "node:test";
import assert from "node:assert/strict";
import {
  shouldSendAuramoviesUserAgentHeader,
  withAuramoviesUserAgentFallback
} from "./auramoviesClientHeaders.js";

test("the custom header carries the Auramovies user agent", async () => {
  const calls = [];
  const result = await withAuramoviesUserAgentFallback(
    "https://addon.example/manifest.json",
    { Accept: "application/json" },
    async (headers) => {
      calls.push(headers);
      return "ok";
    }
  );
  assert.equal(result, "ok");
  assert.deepEqual(calls, [
    {
      Accept: "application/json",
      "X-User-Agent": "AuramoviesTV/0.0.0"
    }
  ]);
});

test("a CORS failure retries once without the header and is remembered", async () => {
  const url = "https://cors-rejecting.example/manifest.json";
  const calls = [];
  const result = await withAuramoviesUserAgentFallback(url, undefined, async (headers) => {
    calls.push(headers);
    if (headers?.["X-User-Agent"]) throw new TypeError("Failed to fetch");
    return "ok";
  });

  assert.equal(result, "ok");
  assert.equal(calls.length, 2);
  assert.equal(calls[0]["X-User-Agent"], "AuramoviesTV/0.0.0");
  assert.deepEqual(calls[1], {});
  assert.equal(shouldSendAuramoviesUserAgentHeader(url), false);

  const headersAfterFailure = [];
  await withAuramoviesUserAgentFallback(url, undefined, async (headers) => {
    headersAfterFailure.push(headers);
    return "ok";
  });
  assert.deepEqual(headersAfterFailure, [{}]);
});

test("non-CORS errors are not retried", async () => {
  const url = "https://http-error.example/manifest.json";
  const calls = [];
  await assert.rejects(
    withAuramoviesUserAgentFallback(url, undefined, async (headers) => {
      calls.push(headers);
      throw new Error("HTTP 500");
    }),
    /HTTP 500/
  );
  assert.equal(calls.length, 1);
});
