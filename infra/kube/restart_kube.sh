#!/bin/bash

# Переходим в папку скрипта, чтобы его можно было запускать откуда угодно
cd "$(dirname "$0")" || exit 1

echo ">>> Запуск кластера"
minikube start --driver=docker --container-runtime=docker --cpus=4 --memory=6000 || exit 1

# Создаёт ConfigMap из файла или обновляет, если он уже есть
apply_configmap() {
  kubectl create configmap "$1" --from-file="$2" --dry-run=client -o yaml | kubectl apply -f -
}

echo ">>> ConfigMap с настройками"
apply_configmap postgres-init ../docker_compose/init-scripts/01-init-db.sql
apply_configmap nginx-conf ../docker_compose/config/nginx.conf
apply_configmap selenoid-config ./nbank-chart/files/browsers.json

echo ">>> Установка Helm-чарта"
helm upgrade --install nbank ./nbank-chart || exit 1

echo ">>> Ждём, пока всё запустится"
kubectl wait --for=condition=Available deployment --all --timeout=600s

echo ">>> Сервисы и поды"
kubectl get svc
kubectl get pods

# Проброс портов: каждую команду запускать в отдельной вкладке
# kubectl port-forward svc/nginx 3000:80
# kubectl port-forward svc/backend 4111:4111
# kubectl port-forward svc/selenoid 4444:4444
# kubectl port-forward svc/selenoid-ui 8081:8080