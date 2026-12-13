# Spring Boot + MySQL on Kubernetes (Minikube) with Jenkins and Nexus

A Spring Boot hello-world web app that stores data in MySQL. It runs on Minikube next to
a Jenkins server, which builds the JAR and publishes it to a Nexus repository.

```
GitHub ──► Jenkins (k8s) ──► ./mvnw test / package ──► Nexus maven-snapshots (k8s)

webapp pod ──► mysql Service ──► MySQL pod ──► mysql-pvc ──► mysql-pv (/data/mysql-pv on the node)
```

## Requirements

- Docker (Docker Desktop), Minikube, kubectl
- Java 17 or newer (the Maven wrapper `./mvnw` downloads Maven itself)
- Docker Desktop with at least 6 GB of memory (Settings → Resources), so Minikube can
  get about 5 GB. With 3–4 GB, Nexus and a Jenkins build together overload the node.

## Quick start

```bash
./deploy.sh
```

`deploy.sh` checks the tools, starts Minikube, validates every YAML file, builds the JAR
and the `helloworld:1` image inside Minikube, applies all manifests, waits for the
rollouts, checks every ConfigMap, Deployment, Service and the PVC, and finally calls the
webapp.

## Project layout

| File | Task | What it does |
|---|---|---|
| `src/` | App | Spring Boot app: `/`, `/db`, `/api/messages` |
| `k8s/jenkins-deployment.yaml` | 1 | Jenkins LTS, auto-configured with Configuration as Code |
| `k8s/nexus-deployment.yaml` | 2 | Nexus Repository 3.99.2 |
| `k8s/mysql-deployment.yaml` | 3 | MySQL 8.4 using `mysql-pvc` |
| `k8s/mysql-configmap.yaml` | 4 | MySQL database, username and password |
| `Jenkinsfile` | 5 | Checkout → Test → Build JAR → Archive → Publish to Nexus → Verify |
| `k8s/webapp-deployment.yaml` | 6 | The Spring Boot webapp |
| `k8s/pv.yaml` | 7 | 2 Gi hostPath PersistentVolume `mysql-pv` |
| `k8s/pvc.yaml` | 8 | PersistentVolumeClaim `mysql-pvc` |
| `k8s/service.yaml` | 9 | Services `webapp`, `mysql`, `nexus`, `jenkins` |
| `deploy.sh` | 10 | Starts Minikube, deploys and checks everything |
| `Dockerfile` | 6 | Runtime image for the webapp |

## Images, URLs and logins

| Component | Image | Open with | Login (lab only) |
|---|---|---|---|
| webapp | `helloworld:1` (built locally) | `kubectl port-forward service/webapp 8080:8080` → http://localhost:8080 | – |
| Jenkins | `jenkins/jenkins:lts-jdk17` | `kubectl port-forward service/jenkins 8083:8080` → http://localhost:8083 | `admin` / `JenkinsLab2026!` |
| Nexus | `sonatype/nexus3:3.99.2` | `kubectl port-forward service/nexus 8081:8081` → http://localhost:8081 | `admin` / `admin123` |
| MySQL | `mysql:8.4` | `kubectl exec -it deploy/mysql -- mysql -u springapp -p helloworld_db` | `springapp` / `SpringApp2026!` |

These passwords are for a local Minikube lab only. Change them in the YAML files before
using this anywhere else, and keep real passwords in a Secret rather than a ConfigMap.

## Commands per task

Run from the repository root.

### Task 1: Jenkins
```bash
kubectl apply -f k8s/jenkins-deployment.yaml
kubectl rollout status deployment/jenkins --timeout=600s
kubectl get deployment,pods -l app=jenkins
kubectl logs deployment/jenkins | grep "Jenkins is fully up and running"
```

### Task 2: Nexus
```bash
kubectl apply -f k8s/nexus-deployment.yaml
kubectl rollout status deployment/nexus --timeout=600s
kubectl get deployment,pods -l app=nexus
kubectl logs deployment/nexus | grep "Started Sonatype Nexus"
```

### Task 3: MySQL
```bash
kubectl apply -f k8s/mysql-deployment.yaml
kubectl rollout status deployment/mysql
kubectl get deployment,pods -l app=mysql
kubectl exec deploy/mysql -- sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE" -e "SELECT VERSION(), DATABASE();"'
```

### Task 4: ConfigMap
```bash
kubectl apply -f k8s/mysql-configmap.yaml
kubectl get configmap
kubectl describe configmap mysql-config
```

### Task 5: Jenkinsfile
Nexus Community Edition blocks all uploads until its End User License Agreement is
accepted. After each fresh Nexus start, sign in to Nexus (`admin` / `admin123`) and accept
it when prompted, or read and accept it through the API:
```bash
curl -u admin:admin123 http://localhost:8081/service/rest/v1/system/eula
```

The job `springboot-k8s-final` is created automatically. Open Jenkins, log in and click
**Build Now**. The stages are Checkout → Test → Build JAR → Archive JAR → Publish to
Nexus → Verify in Nexus. Then check the JAR in Nexus:
```bash
kubectl exec deploy/jenkins -- curl -s -u admin:admin123 \
  "http://nexus:8081/service/rest/v1/search/assets?repository=maven-snapshots&maven.extension=jar"
```
Or open Nexus → Browse → `maven-snapshots` → `com/example/helloworld`.

### Task 6: Webapp
```bash
./mvnw package -DskipTests
minikube image build -t helloworld:1 .
kubectl apply -f k8s/webapp-deployment.yaml
kubectl rollout status deployment/webapp
kubectl get pods -l app=webapp
kubectl port-forward service/webapp 8080:8080 &
curl http://localhost:8080/
curl http://localhost:8080/db
curl -X POST http://localhost:8080/api/messages -H 'Content-Type: application/json' -d '{"content":"hello from k8s"}'
curl http://localhost:8080/api/messages
```

### Task 7: PersistentVolume
```bash
kubectl apply -f k8s/pv.yaml
kubectl get pv mysql-pv
kubectl describe pv mysql-pv
```

### Task 8: PersistentVolumeClaim
```bash
kubectl apply -f k8s/pvc.yaml
kubectl get pvc mysql-pvc
kubectl describe pvc mysql-pvc
```

### Task 9: Services
```bash
kubectl apply -f k8s/service.yaml
kubectl get svc
kubectl get endpoints webapp mysql nexus jenkins
minikube service list
```

### Task 10: Deploy script
```bash
./deploy.sh
```

## Run the app locally (no Kubernetes)

```bash
./mvnw spring-boot:run
curl http://localhost:8080/
```

Without the `kubernetes` profile the app uses an in-memory H2 database.

## Clean up

```bash
kubectl delete -f k8s/
minikube ssh -- sudo rm -rf /data/mysql-pv   # deletes the MySQL data
```
