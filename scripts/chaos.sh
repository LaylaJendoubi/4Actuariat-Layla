#!/usr/bin/env bash
# Demonstrations de panne.
#   chaos.sh version-cassee : met en ligne une version qui echoue 6 fois sur 10
#   chaos.sh trafic         : simule des visiteurs pendant 5 minutes
set -euo pipefail
URL="${URL:-http://192.168.33.10:30081/projet/all}"
case "${1:-}" in
    version-cassee)
        kubectl set env deployment/spring -n devops CHAOS_TAUX_ERREUR=60
        kubectl rollout status deployment/spring -n devops --timeout=600s
        echo "Version cassee en ligne. Kubernetes la croit saine : les sondes repondent !" ;;
    trafic)
        FIN=$((SECONDS + 300)); OK=0; KO=0
        while (( SECONDS < FIN )); do
            if curl -fs --max-time 5 -o /dev/null "$URL"; then OK=$((OK + 1)); else KO=$((KO + 1)); fi
            printf '\rreponses OK : %d   erreurs : %d   ' "$OK" "$KO"
            sleep 0.3
        done; echo ;;
    *)  sed -n '2,4p' "$0"; exit 1 ;;
esac
