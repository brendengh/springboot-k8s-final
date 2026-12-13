#!/usr/bin/env bash
# Task 10: start Minikube and deploy everything, then check that every
# ConfigMap, Deployment and Service exists and is healthy.
set -euo pipefail
cd "$(dirname "$0")"

K8S=k8s
CONFIGMAPS=(mysql-config jenkins-casc)
DEPLOYMENTS=(mysql nexus jenkins webapp)
SERVICES=(mysql nexus jenkins webapp)

step() { printf '\n\033[1;34m==> %s\033[0m\n' "$*"; }
ok()   { printf '  \033[32m[OK]\033[0m %s\n' "$*"; }
fail() { printf '  \033[31m[FAIL]\033[0m %s\n' "$*"; exit 1; }

step "1. Checking required tools"
for tool in docker minikube kubectl java; do
  command -v "$tool" >/dev/null && ok "$tool found" || fail "$tool is not installed"
done

step "2. Starting the Minikube cluster"
if minikube status >/dev/null 2>&1; then
  ok "Minikube is already running"
else
  minikube start --memory=4000 --cpus=4
fi
kubectl config use-context minikube >/dev/null
kubectl get nodes

step "3. Validating the YAML files"
for f in mysql-configmap pv pvc mysql-deployment nexus-deployment jenkins-deployment webapp-deployment service; do
  [ -f "$K8S/$f.yaml" ] || fail "$K8S/$f.yaml is missing"
  kubectl apply --dry-run=client -f "$K8S/$f.yaml" >/dev/null && ok "$f.yaml is valid"
done

step "4. Building the Spring Boot JAR and the webapp image"
./mvnw -q -B package -DskipTests
ok "built $(ls target/*.jar)"
minikube image build -t helloworld:1 .
minikube image ls | grep -q 'helloworld:1' && ok "image helloworld:1 is in Minikube" || fail "image build failed"

step "5. Applying the manifests"
kubectl apply -f "$K8S/mysql-configmap.yaml"
kubectl apply -f "$K8S/pv.yaml" -f "$K8S/pvc.yaml"
kubectl apply -f "$K8S/service.yaml"
kubectl apply -f "$K8S/mysql-deployment.yaml"
kubectl apply -f "$K8S/nexus-deployment.yaml"
kubectl apply -f "$K8S/jenkins-deployment.yaml"
kubectl apply -f "$K8S/webapp-deployment.yaml"

step "6. Waiting for the deployments to be ready (Nexus and Jenkins take a few minutes)"
for d in "${DEPLOYMENTS[@]}"; do
  kubectl rollout status "deployment/$d" --timeout=600s
done

step "7. Checking ConfigMaps, Deployments, Services and storage"
for c in "${CONFIGMAPS[@]}"; do
  kubectl get configmap "$c" >/dev/null 2>&1 && ok "configmap/$c exists" || fail "configmap/$c is missing"
done
for d in "${DEPLOYMENTS[@]}"; do
  ready=$(kubectl get deployment "$d" -o jsonpath='{.status.readyReplicas}')
  [ "${ready:-0}" -ge 1 ] && ok "deployment/$d is ready ($ready/1)" || fail "deployment/$d is not ready"
done
for s in "${SERVICES[@]}"; do
  ep=$(kubectl get endpoints "$s" -o jsonpath='{.subsets[0].addresses[0].ip}' 2>/dev/null || true)
  [ -n "$ep" ] && ok "service/$s -> $ep" || fail "service/$s has no endpoints"
done
pvc=$(kubectl get pvc mysql-pvc -o jsonpath='{.status.phase}')
[ "$pvc" = "Bound" ] && ok "pvc/mysql-pvc is Bound to mysql-pv" || fail "pvc/mysql-pvc is $pvc"

kubectl get configmap,pv,pvc,deployment,service,pods

step "8. Testing the webapp"
kubectl port-forward service/webapp 8080:8080 >/dev/null 2>&1 &
PF=$!
trap 'kill $PF 2>/dev/null || true' EXIT
sleep 3
echo "GET /    -> $(curl -fsS http://localhost:8080/)"
echo "GET /db  -> $(curl -fsS http://localhost:8080/db)"

step "Done. Open the services with:"
echo "  kubectl port-forward service/webapp  8080:8080   # http://localhost:8080"
echo "  kubectl port-forward service/jenkins 8083:8080   # http://localhost:8083  (admin / JenkinsLab2026!)"
echo "  kubectl port-forward service/nexus   8081:8081   # http://localhost:8081  (admin / admin123)"
