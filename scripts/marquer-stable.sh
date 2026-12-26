#!/usr/bin/env bash
# Memorise la version actuelle comme "derniere version stable"
set -euo pipefail
REVISION="$(kubectl get deployment spring -n devops \
    -o jsonpath='{.metadata.annotations.deployment\.kubernetes\.io/revision}')"
kubectl annotate deployment spring -n devops "revision-stable=$REVISION" --overwrite
echo "Revision stable : $REVISION"
