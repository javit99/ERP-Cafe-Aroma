#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
(
  cd ga7/aa4-frontend
  npm ci --no-audit --no-fund
  npm run build -- --outDir ../../web-spring/src/main/resources/static/catalogo --emptyOutDir
)
mvn -B clean package
