/**
 * Lekhani Keyboard — Zero-Telemetry Opt-In Contribution Worker (Cloudflare Workers + D1)
 *
 * Strictly enforces:
 *  - Max payload size: 16 KB
 *  - Only schemaVersion === 1 and allowlisted keys
 *  - NO IP logging, NO headers/User-Agent stored, NO user/device IDs, NO timestamps
 *  - Atomic vote aggregation via UNIQUE (kind, source_key, target_bn)
 */

const MAX_BODY_BYTES = 16 * 1024;
const MAX_ITEMS_PER_BUCKET = 50;
const ALLOWED_LAYOUTS = new Set(["LPS_PHONETIC", "AVRO", "PROBAHO", "NATIONAL", "PROBHAT", "GBOARD", "UNKNOWN"]);
const BENGALI_ONLY_RE = /^[\u0981-\u09E3\u09F0-\u09FF]{2,32}$/;
const BENGALI_LETTER_RE = /[\u0985-\u09B9\u09CE\u09DC-\u09DF]/;
const LATIN_KEY_RE = /^[a-zA-Z'+\-]{3,32}$/;

function jsonResponse(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "POST, GET, OPTIONS",
      "access-control-allow-headers": "content-type",
    },
  });
}

function nfc(value) {
  return typeof value === "string" ? value.trim().normalize("NFC") : "";
}

function isSafeBengali(value) {
  return BENGALI_ONLY_RE.test(value) && BENGALI_LETTER_RE.test(value);
}

function isSafeLatinKey(value) {
  return LATIN_KEY_RE.test(value);
}

async function readBodyBounded(request, maxBytes) {
  if (!request.body) return "";
  const reader = request.body.getReader();
  const chunks = [];
  let total = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      total += value.byteLength;
      if (total > maxBytes) {
        await reader.cancel();
        return null;
      }
      chunks.push(value);
    }
  } finally {
    reader.releaseLock();
  }
  const merged = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    merged.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return new TextDecoder("utf-8").decode(merged);
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          "access-control-allow-origin": "*",
          "access-control-allow-methods": "POST, GET, OPTIONS",
          "access-control-allow-headers": "content-type",
        },
      });
    }

    if (request.method === "GET" && url.pathname === "/v1/health") {
      return jsonResponse({ ok: true, service: "lekhani-contribute" });
    }

    if (request.method !== "POST" || url.pathname !== "/v1/contribute") {
      return jsonResponse({ error: "Not found" }, 404);
    }

    const contentLength = Number(request.headers.get("content-length") || "0");
    if (contentLength > MAX_BODY_BYTES) {
      return jsonResponse({ error: "Payload too large" }, 413);
    }

    const rawText = await readBodyBounded(request, MAX_BODY_BYTES);
    if (rawText === null) {
      return jsonResponse({ error: "Payload too large" }, 413);
    }

    let payload;
    try {
      payload = JSON.parse(rawText);
    } catch {
      return jsonResponse({ error: "Invalid JSON" }, 400);
    }

    if (!payload || typeof payload !== "object" || payload.schemaVersion !== 1) {
      return jsonResponse({ error: "Unsupported schemaVersion" }, 400);
    }

    const layoutHint = ALLOWED_LAYOUTS.has(payload.layoutHint) ? payload.layoutHint : "UNKNOWN";
    const rows = [];
    const seenRows = new Set();

    const pushRow = (kind, sourceKey, targetBn) => {
      if (rows.length >= 200) return;
      const dedupKey = `${kind}:${sourceKey}:${targetBn}`;
      if (seenRows.has(dedupKey)) return;
      seenRows.add(dedupKey);
      rows.push([kind, sourceKey, targetBn, layoutHint]);
    };

    if (Array.isArray(payload.overrides)) {
      for (const item of payload.overrides.slice(0, MAX_ITEMS_PER_BUCKET)) {
        const key = nfc(item?.latin).toLowerCase();
        const bn = nfc(item?.bn);
        if (isSafeLatinKey(key) && isSafeBengali(bn)) {
          pushRow("override", key, bn);
        }
      }
    }

    if (Array.isArray(payload.typoFixes)) {
      for (const item of payload.typoFixes.slice(0, MAX_ITEMS_PER_BUCKET)) {
        const key = nfc(item?.wrong).toLowerCase();
        const bn = nfc(item?.bn);
        if (isSafeLatinKey(key) && isSafeBengali(bn)) {
          pushRow("typo_fix", key, bn);
        }
      }
    }

    if (Array.isArray(payload.shorthands)) {
      for (const item of payload.shorthands.slice(0, MAX_ITEMS_PER_BUCKET)) {
        const key = nfc(item?.abbr).toLowerCase();
        const bn = nfc(item?.bn);
        if (isSafeLatinKey(key) && isSafeBengali(bn)) {
          pushRow("shorthand", key, bn);
        }
      }
    }

    if (Array.isArray(payload.missingWords)) {
      for (const word of payload.missingWords.slice(0, MAX_ITEMS_PER_BUCKET)) {
        const bn = nfc(word);
        if (isSafeBengali(bn)) {
          pushRow("missing_word", "", bn);
        }
      }
    }

    // Optional aggregate word-pair trends (only Bengali-to-Bengali pairs; strictly opt-in).
    if (Array.isArray(payload.wordBigrams)) {
      for (const pair of payload.wordBigrams.slice(0, MAX_ITEMS_PER_BUCKET)) {
        const prev = nfc(pair?.prev);
        const next = nfc(pair?.next);
        if (isSafeBengali(prev) && isSafeBengali(next)) {
          pushRow("word_bigram", prev, next);
        }
      }
    }

    if (rows.length === 0) {
      return jsonResponse({ accepted: 0 });
    }

    const stmt = env.DB.prepare(
      `INSERT INTO community_suggestions (kind, source_key, target_bn, layout_hint, vote_count)
       VALUES (?1, ?2, ?3, ?4, 1)
       ON CONFLICT (kind, source_key, target_bn)
       DO UPDATE SET vote_count = vote_count + 1`
    );

    const batch = rows.map(([kind, sourceKey, targetBn, hint]) =>
      stmt.bind(kind, sourceKey, targetBn, hint)
    );
    await env.DB.batch(batch);

    return jsonResponse({ accepted: rows.length }, 201);
  },
};
