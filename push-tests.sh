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

# amd64 - Intel/AMD, arm64 - Mac на процессорах M
for ARCH in amd64 arm64; do
  echo ">>> Сборка образа под $ARCH"
  docker build --platform "linux/$ARCH" -t "$IMAGE_NAME:$ARCH" .

  echo ">>> Тегирование образа: $FULL_IMAGE_NAME-$ARCH"
  docker tag "$IMAGE_NAME:$ARCH" "$FULL_IMAGE_NAME-$ARCH"

  echo ">>> Отправка образа: $FULL_IMAGE_NAME-$ARCH"
  docker push "$FULL_IMAGE_NAME-$ARCH"
done

# Объединяем оба образа под одним тегом, Docker сам выберет подходящий
echo ">>> Создание общего тега: $FULL_IMAGE_NAME"
docker buildx imagetools create -t "$FULL_IMAGE_NAME" "$FULL_IMAGE_NAME-amd64" "$FULL_IMAGE_NAME-arm64"

# Вывод итогов
echo ">>> Готово. Скачать образ: docker pull $FULL_IMAGE_NAME"