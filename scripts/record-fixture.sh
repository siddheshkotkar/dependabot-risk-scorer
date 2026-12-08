#!/usr/bin/env bash
# Records a real Dependabot PR as a test fixture under src/test/resources/fixtures/prs/<owner>/<repo>/pr-<N>/
#
#   pull-request.json        PR details from the REST API            (always; never expires)
#   pr.diff                  unified diff of the PR                  (always; never expires)
#   webhook-<action>.json    payload of our App's webhook deliveries (only if our App received events
#                            for this PR in the last 3 days, and GITHUB_APP_ID / _PRIVATE_KEY_PATH are set)
#
# expected.json (the correct answer) is NOT generated: it must be written by a human.
#
# Usage:  scripts/record-fixture.sh <owner/repo> <pr-number>
# Needs:  gh (logged in), python3, curl, openssl. Reads GITHUB_APP_* from the environment or ./.env.
set -euo pipefail

REPO="${1:?usage: $0 <owner/repo> <pr-number>}"
PR="${2:?usage: $0 <owner/repo> <pr-number>}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/src/test/resources/fixtures/prs/$REPO/pr-$PR"
mkdir -p "$OUT"

pretty() { python3 -I -c 'import json,sys; json.dump(json.load(sys.stdin), sys.stdout, indent=2, ensure_ascii=False); print()'; }

# 1. PR details + diff (your gh login; works for any public repo)
gh api "repos/$REPO/pulls/$PR" | pretty > "$OUT/pull-request.json"
gh api -H "Accept: application/vnd.github.diff" "repos/$REPO/pulls/$PR" > "$OUT/pr.diff"
author=$(python3 -I -c 'import json,sys; print(json.load(open(sys.argv[1]))["user"]["login"])' "$OUT/pull-request.json")
echo "recorded $REPO#$PR (author: $author): pull-request.json, pr.diff ($(wc -l < "$OUT/pr.diff" | tr -d ' ') lines)"

# 2. Webhook payloads our App received for this PR (optional)
if [ -z "${GITHUB_APP_ID:-}" ] && [ -f "$ROOT/.env" ]; then
  GITHUB_APP_ID=$(grep '^GITHUB_APP_ID=' "$ROOT/.env" | cut -d= -f2-)
  GITHUB_APP_PRIVATE_KEY_PATH=$(grep '^GITHUB_APP_PRIVATE_KEY_PATH=' "$ROOT/.env" | cut -d= -f2-)
fi
if [ -z "${GITHUB_APP_ID:-}" ] || [ ! -f "${GITHUB_APP_PRIVATE_KEY_PATH:-/nonexistent}" ]; then
  echo "no GitHub App credentials: skipping webhook payloads"
  exit 0
fi

# App JWT (RS256), valid 9 minutes
b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
now=$(date +%s)
jwt_header=$(printf '{"alg":"RS256","typ":"JWT"}' | b64url)
jwt_payload=$(printf '{"iat":%d,"exp":%d,"iss":"%s"}' $((now - 60)) $((now + 540)) "$GITHUB_APP_ID" | b64url)
jwt_sig=$(printf '%s.%s' "$jwt_header" "$jwt_payload" | openssl dgst -sha256 -sign "$GITHUB_APP_PRIVATE_KEY_PATH" -binary | b64url)
JWT="$jwt_header.$jwt_payload.$jwt_sig"
app_api() { curl -sS --fail -H "Authorization: Bearer $JWT" -H "Accept: application/vnd.github+json" "https://api.github.com$1"; }

# All ORIGINAL (not redelivered) pull_request deliveries, newest first. The list endpoint has no PR
# number, so each one is fetched and checked; the newest one per action for THIS PR is kept.
candidates=$(app_api "/app/hook/deliveries?per_page=100" | python3 -I -c '
import json, sys
for d in json.load(sys.stdin):
    if d["event"] == "pull_request" and not d["redelivery"]:
        print(d["id"], d["action"])
' || true)

saved=0
saved_actions=" "
while read -r id action; do
  [ -z "${id:-}" ] && continue
  case "$saved_actions" in *" $action "*) continue ;; esac   # already have a newer one
  app_api "/app/hook/deliveries/$id" > "$OUT/.delivery.tmp"
  matches=$(python3 -I -c '
import json, sys
p = json.load(open(sys.argv[1]))["request"]["payload"]
print("yes" if p.get("repository", {}).get("full_name") == sys.argv[2] and str(p.get("number")) == sys.argv[3] else "no")
' "$OUT/.delivery.tmp" "$REPO" "$PR")
  if [ "$matches" = "yes" ]; then
    # Only the payload (body) is kept. Headers, including the signature, are not saved.
    python3 -I -c 'import json,sys; json.dump(json.load(open(sys.argv[1]))["request"]["payload"], sys.stdout, indent=2, ensure_ascii=False); print()' \
      "$OUT/.delivery.tmp" > "$OUT/webhook-$action.json"
    echo "  + webhook-$action.json (delivery $id)"
    saved=$((saved + 1))
    saved_actions="$saved_actions$action "
  fi
done <<< "$candidates"
rm -f "$OUT/.delivery.tmp"
[ "$saved" -eq 0 ] && echo "  (no recent webhook deliveries for this PR)"
exit 0
