#!/usr/bin/env zsh
set -euo pipefail

API_URL="${API_URL:-http://localhost:8081}"
REDIRECT_URL="${REDIRECT_URL:-http://localhost:8082}"

echo "==> Checking api-service..."
curl -sf "${API_URL}/actuator/health" >/dev/null || {
  echo "api-service not reachable at ${API_URL}"
  echo "Start services first (see LOCAL_SETUP.md)."
  exit 1
}

echo "==> Creating short URL..."
RESPONSE=$(curl -sf -X POST "${API_URL}/api/v1/urls" \
  -H 'Content-Type: application/json' \
  -d '{"longUrl":"https://example.com/docs"}')
echo "${RESPONSE}"

CODE=$(echo "${RESPONSE}" | sed -n 's/.*"shortCode":"\([^"]*\)".*/\1/p')
if [[ -z "${CODE}" ]]; then
  echo "Could not parse shortCode from response."
  exit 1
fi

echo ""
echo "==> Redirect (3 clicks)..."
for i in 1 2 3; do
  curl -sf -o /dev/null -w "  request ${i}: HTTP %{http_code} -> %{redirect_url}\n" \
    "${REDIRECT_URL}/${CODE}"
done

echo ""
echo "==> Waiting for analytics..."
sleep 3

echo "==> Stats..."
curl -sf "${API_URL}/api/v1/urls/${CODE}/stats"
echo ""
echo ""
echo "Done. Open in browser: ${REDIRECT_URL}/${CODE}"
