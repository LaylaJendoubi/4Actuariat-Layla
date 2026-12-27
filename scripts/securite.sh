#!/usr/bin/env bash
# DevSecOps : cherche les failles connues avec Trivy et ecrit les rapports.
# Usage : securite.sh <version des images>     exemple : securite.sh 1.0.7
set -euo pipefail
cd "$(dirname "$0")/.."
TAG="${1:?Indique la version, par exemple 1.0.7}"
PREFIXE="jendoubilayla/jendoubilayla-4actuariat-gestionprojets"
TRIVY="aquasec/trivy:0.77.0"          # version fixe, jamais "latest"

mkdir -p rapports
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

# Trivy recoit une COPIE de l'image : il n'a pas acces au Docker de la machine
trivy() {
    docker run --rm --network host -v "$TMP":/scan:ro -v "$PWD/k8s":/k8s:ro \
        -v trivy-cache:/root/.cache/ "$TRIVY" --quiet "$@"
}

for PARTIE in backend frontend; do
    echo "=== Image $PARTIE:$TAG ==="
    docker save "$PREFIXE-$PARTIE:$TAG" -o "$TMP/$PARTIE.tar"
    trivy image --input "/scan/$PARTIE.tar" --scanners vuln --pkg-types os \
        --severity HIGH,CRITICAL | tee "rapports/trivy-$PARTIE.txt"
    rm -f "$TMP/$PARTIE.tar"
done

echo "=== Fichiers Kubernetes ==="
trivy config --severity HIGH,CRITICAL /k8s | tee rapports/trivy-kubernetes.txt
echo "Rapports ecrits dans le dossier rapports/"
