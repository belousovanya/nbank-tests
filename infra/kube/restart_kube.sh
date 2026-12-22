#!/bin/bash

# Переходим в папку скрипта, чтобы его можно было запускать откуда угодно
cd "$(dirname "$0")" || exit 1

echo ">>> Запуск кластера"
if ! minikube status > /dev/null 2>&1; then
  minikube start --driver=docker --container-runtime=docker --cpus=4 --memory=6000 || exit 1
fi

# Создаёт ConfigMap из файла или обновляет, если он уже есть
apply_configmap() {
  kubectl create configmap "$1" --from-file="$2" --dry-run=client -o yaml | kubectl apply -f -
}

echo ">>> ConfigMap с настройками"
apply_configmap postgres-init ../docker_compose/init-scripts/01-init-db.sql
apply_configmap nginx-conf ../docker_compose/config/nginx.conf
apply_configmap selenoid-config ./nbank-chart/files/browsers.json

echo ">>> Секрет с доступом к базе"
kubectl create secret generic postgres-credentials \
  --from-literal=username=postgres \
  --from-literal=password=postgres \
  --dry-run=client -o yaml | kubectl apply -f -

echo ">>> Установка Helm-чарта"
helm upgrade --install nbank ./nbank-chart || exit 1

echo ">>> Ждём, пока всё запустится"
kubectl wait --for=condition=Available deployment --all --timeout=600s

echo ">>> Сервисы и поды"
kubectl get svc
kubectl get pods

echo ">>> Мониторинг: Prometheus и Grafana"
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo add elastic https://helm.elastic.co
helm repo update
helm upgrade --install monitoring prometheus-community/kube-prometheus-stack \
  -n monitoring --create-namespace -f monitoring-values.yaml || exit 1

echo ">>> Подключаем метрики бэкенда"
kubectl create secret generic backend-basic-auth \
  --from-literal=username=admin \
  --from-literal=password=admin \
  -n monitoring --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f spring-monitoring.yaml

echo ">>> Устанавливаем логирование"
helm upgrade --install logging ./logging-chart -n logging --create-namespace || exit 1
helm upgrade --install filebeat elastic/filebeat -n logging -f filebeat-values.yaml || exit 1

# Проброс портов: каждую команду запускать в отдельной вкладке
# kubectl port-forward svc/nginx 3000:80
# kubectl port-forward svc/backend 4111:4111
# kubectl port-forward svc/selenoid 4444:4444
# kubectl port-forward svc/selenoid-ui 8081:8080
# kubectl port-forward svc/monitoring-kube-prometheus-prometheus -n monitoring 3001:9090
# kubectl port-forward svc/monitoring-grafana -n monitoring 3002:80
# kubectl port-forward svc/kibana -n logging 5601:5601