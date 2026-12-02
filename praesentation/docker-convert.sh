#!/usr/bin/env bash
# Baut die Präsentation (praesentation.adoc) mit Docker zu einer Webseite in build/.
#
# Verwendung:  ./docker-convert.sh
# Danach:      build/index.html im Browser öffnen
#
# Dasselbe Skript verwendet der GitHub-Workflow (.github/workflows/build-and-deploy.yml).
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUTPUT_DIR="build"
SOURCE_FILE="praesentation.adoc"

# shellcheck source=docker-convert-util.sh
source "${PROJECT_DIR}/docker-convert-util.sh"

check_docker

rm -rf "${PROJECT_DIR:?}/${OUTPUT_DIR}"
mkdir -p "${PROJECT_DIR}/${OUTPUT_DIR}"

echo "Baue ${SOURCE_FILE} mit ${ASCIIDOCTOR_IMAGE} ..."
run_in_container asciidoctor-revealjs \
  --destination-dir "${OUTPUT_DIR}" \
  --out-file index.html \
  "${SOURCE_FILE}"

copy_assets

echo "Fertig: ${PROJECT_DIR}/${OUTPUT_DIR}/index.html"
