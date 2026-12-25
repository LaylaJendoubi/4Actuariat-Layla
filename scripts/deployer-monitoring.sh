#!/usr/bin/env bash
# Transforme les fichiers de monitoring/ en ConfigMaps, puis deploie le Pod
set -euo pipefail
cd "$(dirname "$0")/.."

configmap() {   # configmap <nom> <fichier ou dossier>
    kubectl create configmap "$1" -n devops --from-file="$2" --dry-run=client -o yaml | kubectl apply -f -
}
configmap prometheus-config   monitoring/prometheus
configmap alertmanager-config monitoring/alertmanager
configmap grafana-datasources monitoring/grafana/datasource.yml
configmap grafana-providers   monitoring/grafana/provider.yml
configmap grafana-dashboards  monitoring/grafana/dashboards

kubectl apply -f k8s/monitoring.yaml
# Un Pod ne relit pas sa configuration tout seul : on le redemarre
kubectl rollout restart deployment/monitoring -n devops
kubectl rollout status deployment/monitoring -n devops --timeout=600s
