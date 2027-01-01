/**
 * Hiểu Đơn (MedRead VN) — Secure Gemini AI Proxy on Cloudflare Workers
 *
 * Benefits:
 * - Zero Gemini API keys embedded in the Android APK.
 * - Supports rotating multiple Gemini API keys (comma-separated in GEMINI_API_KEYS secret)
 *   with automatic failover on HTTP 429 (quota), 503 (high demand), or 403.
 * - Explicit Singapore region placement (gcp:asia-southeast1) + automatic US Durable Object
 *   relay (locationHint: "wnam") whenever traffic lands in a Gemini-blocked PoP (e.g. HKG),
 *   eliminating HTTP 400 "User location is not supported for the API use".
 * - Optional shared app client token (APP_CLIENT_TOKEN) verified with Web Crypto timing-safe compare.
 */

import { DurableObject } from "cloudflare:workers";

const GEMINI_ORIGIN = "https://generativelanguage.googleapis.com";
const MAX_BODY_BYTES = 18 * 1024 * 1024; // 18 MB (supports multi-page scans & PDFs)
const GENERATE_ROUTE_REGEX = /^\/v1beta\/models\/([a-zA-Z0-9._-]+):generateContent$/;

// Cloudflare PoPs where Google Gemini API returns 400 "User location is not supported"
const GEO_BLOCKED_COLOS = new Set([
  "HKG", "MFM", "PEK", "PVG", "SHA", "CAN", "SZX", "CTU", "CKG", "WUH", "XIY",
  "NKG", "HGH", "TSN", "DLC", "SHE", "FOC", "XMN", "CSX", "KMG", "TAO",
  "MOW", "DME", "LED", "MSQ", "THR", "DAM", "FNJ", "HAV"
]);

function jsonResponse(payload, status = 200) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store"
    }
  });
}

async function timingSafeTokenEqual(provided, expected) {
  const enc = new TextEncoder();
  const aHash = await crypto.subtle.digest("SHA-256", enc.encode(provided));
  const bHash = await crypto.subtle.digest("SHA-256", enc.encode(expected));
  const a = new Uint8Array(aHash);
  const b = new Uint8Array(bHash);
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a[i] ^ b[i];
  }
  return diff === 0;
}

function loadKeyPool(env) {
  const multi = (env.GEMINI_API_KEYS || "")
    .split(/[\n,;]+/)
    .map((k) => k.trim())
    .filter(Boolean);
  const single = (env.GEMINI_API_KEY || "").trim();
  const combined = single && !multi.includes(single) ? [...multi, single] : multi;
  return combined;
}

function pickStartIndex(length) {
  if (length <= 1) return 0;
  const buf = new Uint32Array(1);
  crypto.getRandomValues(buf);
  return buf[0] % length;
}

function isGeoBlockedPayload(status, text) {
  return status === 400 && /location is not supported/i.test(text || "");
}

async function forwardWithKeyRotation({ method, upstreamUrl, bodyBuffer, contentType, keys }) {
  const start = pickStartIndex(keys.length);
  let lastResponse = null;

  for (let attempt = 0; attempt < keys.length; attempt++) {
    const apiKey = keys[(start + attempt) % keys.length];
    const headers = new Headers();
    headers.set("x-goog-api-key", apiKey);
    if (contentType) {
      headers.set("content-type", contentType);
    }

    const upstreamResp = await fetch(upstreamUrl, {
      method,
      headers,
      body: bodyBuffer
    });

    if (upstreamResp.ok) {
      return upstreamResp;
    }

    lastResponse = upstreamResp;
    // Rotate to next API key if quota/rate-limit/key-error/temporary overload occurs
    const shouldRotate =
      upstreamResp.status === 429 ||
      upstreamResp.status === 503 ||
      upstreamResp.status === 403 ||
      upstreamResp.status === 401;

    if (!shouldRotate) {
      return upstreamResp;
    }

    // Drain failed response body before trying next key to free connection resources
    await upstreamResp.arrayBuffer().catch(() => {});
  }

  return lastResponse;
}

async function relayViaUsDurableObject(env, { method, upstreamUrl, bodyBuffer, contentType }) {
  const shard = pickStartIndex(4);
  const id = env.GEMINI_US_RELAY.idFromName(`us-relay-v1-${shard}`);
  const stub = env.GEMINI_US_RELAY.get(id, { locationHint: "wnam" });
  const headers = new Headers();
  headers.set("x-upstream-url", upstreamUrl);
  if (contentType) {
    headers.set("content-type", contentType);
  }
  return stub.fetch("https://us-relay.internal/forward", {
    method,
    headers,
    body: bodyBuffer
  });
}

async function forwardWithGeoProtection(request, env, { method, upstreamUrl, bodyBuffer, contentType, keys }) {
  const colo = (request.cf && request.cf.colo ? String(request.cf.colo) : "").toUpperCase();
  const hasUsRelay = Boolean(env.GEMINI_US_RELAY);

  // If this edge PoP is known to be geo-blocked by Google Gemini (e.g. HKG), relay directly via US
  if (hasUsRelay && GEO_BLOCKED_COLOS.has(colo)) {
    return relayViaUsDurableObject(env, { method, upstreamUrl, bodyBuffer, contentType });
  }

  const resp = await forwardWithKeyRotation({
    method,
    upstreamUrl,
    bodyBuffer,
    contentType,
    keys
  });

  if (resp.status === 400 && hasUsRelay) {
    const errText = await resp.text();
    if (isGeoBlockedPayload(resp.status, errText)) {
      return relayViaUsDurableObject(env, { method, upstreamUrl, bodyBuffer, contentType });
    }
    return new Response(errText, {
      status: resp.status,
      headers: {
        "content-type": resp.headers.get("content-type") || "application/json; charset=utf-8",
        "cache-control": "no-store"
      }
    });
  }

  return resp;
}

export class GeminiUsRelay extends DurableObject {
  async fetch(request) {
    const upstreamUrl = request.headers.get("x-upstream-url") || "";
    if (!upstreamUrl.startsWith(`${GEMINI_ORIGIN}/v1beta/models`)) {
      return jsonResponse({ error: { message: "Invalid upstream target." } }, 400);
    }
    const keys = loadKeyPool(this.env);
    if (keys.length === 0) {
      return jsonResponse(
        { error: { message: "Proxy chưa cấu hình Secret GEMINI_API_KEYS trên Cloudflare." } },
        500
      );
    }
    const bodyBuffer = request.method === "POST" ? await request.arrayBuffer() : null;
    const contentType = request.headers.get("content-type") || null;
    const resp = await forwardWithKeyRotation({
      method: request.method,
      upstreamUrl,
      bodyBuffer,
      contentType,
      keys
    });
    return new Response(resp.body, {
      status: resp.status,
      headers: {
        "content-type": resp.headers.get("content-type") || "application/json; charset=utf-8",
        "cache-control": "no-store",
        "x-hieudon-relay": "us-wnam"
      }
    });
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname;

    // 1. Health check endpoint
    if (request.method === "GET" && (path === "/" || path === "/health")) {
      const keys = loadKeyPool(env);
      const colo = request.cf && request.cf.colo ? String(request.cf.colo) : "unknown";
      return jsonResponse({
        ok: true,
        service: "hieudon-gemini-proxy",
        keysConfigured: keys.length,
        colo,
        geoRelayEnabled: Boolean(env.GEMINI_US_RELAY)
      });
    }

    // 2. Verify optional APP_CLIENT_TOKEN (protects proxy from unauthorized third parties)
    const expectedToken = (env.APP_CLIENT_TOKEN || "").trim();
    if (expectedToken.length > 0) {
      const providedToken = (request.headers.get("x-hieudon-token") || "").trim();
      const valid = await timingSafeTokenEqual(providedToken, expectedToken);
      if (!valid) {
        return jsonResponse(
          { error: { message: "Unauthorized app client token." } },
          401
        );
      }
    }

    // 3. Load Gemini API key pool from Worker Secrets
    const keys = loadKeyPool(env);
    if (keys.length === 0) {
      return jsonResponse(
        { error: { message: "Proxy chưa cấu hình Secret GEMINI_API_KEYS trên Cloudflare." } },
        500
      );
    }

    // 4. Route: GET /v1beta/models (dynamic model discovery)
    if (request.method === "GET" && path === "/v1beta/models") {
      const upstreamUrl = `${GEMINI_ORIGIN}/v1beta/models${url.search}`;
      const resp = await forwardWithGeoProtection(request, env, {
        method: "GET",
        upstreamUrl,
        bodyBuffer: null,
        contentType: null,
        keys
      });
      return new Response(resp.body, {
        status: resp.status,
        headers: {
          "content-type": resp.headers.get("content-type") || "application/json; charset=utf-8",
          "cache-control": "no-store"
        }
      });
    }

    // 5. Route: POST /v1beta/models/{model}:generateContent
    if (request.method === "POST" && GENERATE_ROUTE_REGEX.test(path)) {
      const contentLength = Number(request.headers.get("content-length") || "0");
      if (contentLength > MAX_BODY_BYTES) {
        return jsonResponse(
          { error: { message: "Tệp gửi lên vượt quá giới hạn 18MB." } },
          413
        );
      }

      const bodyBuffer = await request.arrayBuffer();
      if (bodyBuffer.byteLength > MAX_BODY_BYTES) {
        return jsonResponse(
          { error: { message: "Tệp gửi lên vượt quá giới hạn 18MB." } },
          413
        );
      }

      const upstreamUrl = `${GEMINI_ORIGIN}${path}`;
      const resp = await forwardWithGeoProtection(request, env, {
        method: "POST",
        upstreamUrl,
        bodyBuffer,
        contentType: request.headers.get("content-type") || "application/json; charset=utf-8",
        keys
      });

      return new Response(resp.body, {
        status: resp.status,
        headers: {
          "content-type": resp.headers.get("content-type") || "application/json; charset=utf-8",
          "cache-control": "no-store"
        }
      });
    }

    return jsonResponse({ error: { message: "Route not found." } }, 404);
  }
};
