-- Cloudflare D1 (SQLite) schema for Lekhani opt-in community contributions
-- Stores ONLY aggregated atomic mappings and vote counts — ZERO user IDs, IPs, or raw sentences.

CREATE TABLE IF NOT EXISTS community_suggestions (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  kind        TEXT NOT NULL CHECK (kind IN ('override', 'typo_fix', 'missing_word', 'shorthand', 'word_bigram')),
  source_key  TEXT NOT NULL,
  target_bn   TEXT NOT NULL,
  layout_hint TEXT NOT NULL DEFAULT 'UNKNOWN',
  vote_count  INTEGER NOT NULL DEFAULT 1,
  status      TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'approved', 'rejected')),
  UNIQUE (kind, source_key, target_bn)
);

CREATE INDEX IF NOT EXISTS idx_suggestions_status_votes
  ON community_suggestions (status, vote_count DESC);
