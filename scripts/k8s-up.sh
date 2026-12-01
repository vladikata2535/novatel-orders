#!/usr/bin/env bash
set -euo pipefail

CLUSTER_NAME="${CLUSTER_NAME:-novatel}"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SERVICES=(order-service billing-service provisioning-service notification-service api-gateway web)

for tool in docker kind kubectl; do
  if ! command -v "${tool}" > /dev/null; then
    echo "${tool} is required but was not found on PATH" >&2
    exit 1
  fi
done

if kind get clusters | grep -qx "${CLUSTER_NAME}"; then
  echo "Using existing kind cluster ${CLUSTER_NAME}"
else
  kind create cluster --name "${CLUSTER_NAME}" --config "${ROOT_DIR}/k8s/kind-cluster.yaml"
fi

echo "Building images"
docker compose -f "${ROOT_DIR}/docker-compose.yml" build "${SERVICES[@]}"

echo "Loading images into the cluster"
for service in "${SERVICES[@]}"; do
  kind load docker-image "novatel/${service}:local" --name "${CLUSTER_NAME}"
done

echo "Applying manifests"
kubectl apply -k "${ROOT_DIR}/k8s/overlays/local"

echo "Waiting for rollout"
kubectl -n novatel rollout status statefulset/kafka --timeout=300s
kubectl -n novatel rollout status statefulset/postgres --timeout=300s
for service in "${SERVICES[@]}"; do
  kubectl -n novatel rollout status "deployment/${service}" --timeout=600s
done

kubectl -n novatel get pods
echo
echo "Web app:     http://localhost:30000"
echo "API gateway: http://localhost:30080"
