#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${POSTGRES_PASSWORD:?}" "${PORTAL_JWT_SECRET:?}" "${PORTAL_ADMIN_EMAIL:?}" "${PORTAL_ADMIN_PASSWORD:?}"
cluster=portal-colab
if kind get clusters | grep -Fxq "$cluster"; then
  echo "Cluster $cluster already exists. Refusing to overwrite it." >&2
  exit 1
fi
kind create cluster --name "$cluster" --wait 180s
portal_kubectl() {
  kubectl --context "kind-$cluster" "$@"
}
kind load docker-image --name "$cluster" portal-colab/{identity-service,employee-service,request-service,notification-service,api-gateway,web}:local
portal_kubectl create configmap postgres-init --from-file=infrastructure/postgres/init.sql
printf '%s\n' "POSTGRES_PASSWORD=$POSTGRES_PASSWORD" "PORTAL_JWT_SECRET=$PORTAL_JWT_SECRET" \
  "PORTAL_ADMIN_EMAIL=$PORTAL_ADMIN_EMAIL" "PORTAL_ADMIN_PASSWORD=$PORTAL_ADMIN_PASSWORD" |
  portal_kubectl create secret generic portal-local --from-env-file=/dev/stdin

for group in "postgres redis kafka" "identity-service employee-service request-service notification-service" "api-gateway web"; do
  for service in $group; do
    portal_kubectl apply -f "infrastructure/kind/$service.yaml"
  done
  for service in $group; do
    portal_kubectl rollout status "deployment/$service" --timeout=300s
  done
done
