#!/usr/bin/env bash
# Auto-reparation : revient a la version STABLE memorisee, pas a "la precedente".
# Usage : remedier.sh <nom de l'alerte> <heure de debut de l'alerte>
set -euo pipefail
cd "$(dirname "$0")/.."
ALERTE="${1:-manuel}"; DEBUT="${2:-}"

lire() { kubectl get deployment spring -n devops -o jsonpath="{.metadata.annotations.$1}"; }
ACTUELLE="$(lire 'deployment\.kubernetes\.io/revision')"
STABLE="$(lire 'revision-stable')"
echo "Alerte : $ALERTE | revision actuelle : $ACTUELLE | revision stable : ${STABLE:-aucune}"

if [[ -z "$STABLE" ]]; then
    echo "Aucune version stable connue : intervention humaine necessaire."; exit 0
fi
if [[ "$ACTUELLE" == "$STABLE" ]]; then
    echo "La version stable tourne deja : la panne ne vient pas d'un deploiement."
    echo "Aucun retour arriere effectue. Verifier MySQL, le reseau et la memoire."; exit 0
fi

kubectl rollout undo deployment/spring -n devops --to-revision="$STABLE"
kubectl rollout status deployment/spring -n devops --timeout=600s
bash scripts/marquer-stable.sh      # le retour arriere cree un nouveau numero de revision

FIN="$(date +%s)"
DEPART="$(date -d "${DEBUT:-now}" +%s 2>/dev/null || echo "$FIN")"
echo "Service retabli sur la version stable en $(( FIN > DEPART ? FIN - DEPART : 0 )) secondes."
