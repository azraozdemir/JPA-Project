#!/usr/bin/env bash
# Hilfsfunktionen für docker-convert.sh (wird mit "source" eingebunden, nicht direkt ausgeführt).

# Asciidoctor-Image mit dem reveal.js-Konverter (Version fest, damit der Build reproduzierbar ist)
ASCIIDOCTOR_IMAGE="${ASCIIDOCTOR_IMAGE:-asciidoctor/docker-asciidoctor:1.108.1}"

# Bricht mit einer verständlichen Meldung ab, wenn Docker fehlt oder nicht läuft
check_docker() {
  if ! command -v docker >/dev/null 2>&1; then
    echo "Fehler: Docker ist nicht installiert." >&2
    exit 1
  fi
  if ! docker info >/dev/null 2>&1; then
    echo "Fehler: Docker läuft nicht. Bitte Docker Desktop starten." >&2
    exit 1
  fi
}

# Führt einen Befehl im Asciidoctor-Container aus. Der Projektordner ist als /documents eingebunden,
# der Container läuft mit der eigenen Benutzer-ID, damit die erzeugten Dateien dir gehören (nicht root).
run_in_container() {
  docker run --rm \
    --user "$(id -u):$(id -g)" \
    --volume "${PROJECT_DIR}:/documents" \
    --workdir /documents \
    "${ASCIIDOCTOR_IMAGE}" \
    "$@"
}

# Kopiert, was die erzeugte Seite zusätzlich braucht (Aussehen und Bilder), neben die index.html
copy_assets() {
  cp "${PROJECT_DIR}/theme.css" "${PROJECT_DIR}/${OUTPUT_DIR}/"
  if [ -d "${PROJECT_DIR}/images" ]; then
    cp -R "${PROJECT_DIR}/images" "${PROJECT_DIR}/${OUTPUT_DIR}/"
  fi
}
