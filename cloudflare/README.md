# Lekhani Opt-In Contribution Worker (Cloudflare Workers + D1)

Zero-telemetry edge endpoint that aggregates opt-in dictionary/override/bigram suggestions by `vote_count`. Never stores IPs, headers, device IDs, timestamps, or raw sentences.

## Deploy

```bash
cd cloudflare
npx wrangler login
npx wrangler d1 create lekhani-suggestions
# Paste the returned database_id into wrangler.toml
npx wrangler d1 execute lekhani-suggestions --remote --file=./schema.sql
npx wrangler deploy
```

## Export Approved Suggestions

```bash
npx wrangler d1 execute lekhani-suggestions --remote \
  --command "SELECT kind, source_key, target_bn, vote_count FROM community_suggestions WHERE status = 'pending' AND vote_count >= 3 ORDER BY vote_count DESC;"
```

## Endpoints

- `GET /v1/health` → `{ "ok": true, "service": "lekhani-contribute" }`
- `POST /v1/contribute` → accepts `schemaVersion: 1` JSON (max 16 KB) with `overrides`, `typoFixes`, `shorthands`, `missingWords`, and optional `wordBigrams`.
