#!/usr/bin/env bash
# Publish the generated OpenAPI 3.0 document to the internal developer portal.
#
# Required environment:
#   PORTAL_URL    Base URL of the internal portal API (TLS 1.3 only).
#   PORTAL_TOKEN  Bearer token for the portal's publishing API.
# Optional:
#   API_ID        Portal identifier for this API (default: auto-insurance-quote-api).
set -euo pipefail

cd "$(dirname "$0")/.."

API_ID="${API_ID:-auto-insurance-quote-api}"
SPEC="openapi/quotes-api.yaml"

: "${PORTAL_URL:?PORTAL_URL must be set}"
: "${PORTAL_TOKEN:?PORTAL_TOKEN must be set}"

echo "Regenerating ${SPEC} ..."
python scripts/export_openapi.py

VERSION="$(python - <<'PY'
import yaml
with open("openapi/quotes-api.yaml") as handle:
    print(yaml.safe_load(handle)["info"]["version"])
PY
)"

echo "Publishing ${API_ID} v${VERSION} to ${PORTAL_URL} ..."
curl --fail --silent --show-error \
    --tlsv1.3 --tls-max 1.3 \
    -X PUT "${PORTAL_URL%/}/apis/${API_ID}/versions/${VERSION}/spec" \
    -H "Authorization: Bearer ${PORTAL_TOKEN}" \
    -H "Content-Type: application/yaml" \
    --data-binary "@${SPEC}"

echo
echo "Published ${API_ID} v${VERSION}."
