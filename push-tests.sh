#!/bin/bash
set -e # остановиться на первой же ошибке

# Настройка
IMAGE_NAME=nbank-tests
DOCKERHUB_USERNAME=belousovanyaa
TAG=${1:-latest} # аргумент запуска
FULL_IMAGE_NAME="$DOCKERHUB_USERNAME/$IMAGE_NAME:$TAG"

# Токен берём из переменной окружения, в файле его не храним
: "${DOCKERHUB_TOKEN:?Задай переменную DOCKERHUB_TOKEN}"

# Логин в Docker Hub по токену
echo ">>> Логин в Docker Hub"
printf '%s' "$DOCKERHUB_TOKEN" | docker login -u "$DOCKERHUB_USERNAME" --password-stdin

# Тегирование образа
echo ">>> Тегирование образа: $FULL_IMAGE_NAME"
docker tag "$IMAGE_NAME" "$FULL_IMAGE_NAME"

# Отправка образа
echo ">>> Отправка образа"
docker push "$FULL_IMAGE_NAME"

# Вывод итогов
echo ">>> Готово. Скачать образ: docker pull $FULL_IMAGE_NAME"