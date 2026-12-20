#!/bin/bash
# Поднимает тестовое окружение через Docker Compose, прогоняет API и UI тесты
# в контейнере и останавливает окружение, даже если тесты упали.
#
# Запуск из любой папки: ./run-tests-with-docker-compose.sh

# Работаем из корня проекта, где лежит скрипт
cd "$(dirname "$0")" || exit 1

# Настройка
IMAGE_NAME=nbank-tests
COMPOSE_FILE=infra/docker_compose/docker-compose.yml
BROWSERS_FILE=infra/docker_compose/config/browsers.json
PROFILES="api ui"
TIMESTAMP=$(date +"%Y%m%d_%H%M")
TEST_OUTPUT_DIR=./test-output/$TIMESTAMP

# Адреса сервисов для тестов внутри контейнера.
# localhost внутри контейнера - это сам контейнер, поэтому до сервисов
# на компьютере достаём через host.docker.internal.
# Его же видят и контейнеры с браузерами в Selenoid.
APIBASEURL=http://host.docker.internal:4111
UIBASEURL=http://host.docker.internal:3000
SELENOID_URL=http://host.docker.internal:4444
SELENOID_UI_URL=http://host.docker.internal:6567
DB_URL=jdbc:postgresql://host.docker.internal:5433/nbank

# Остановка окружения. Срабатывает при любом выходе из скрипта:
# тесты прошли, упали, сломалась сборка или нажали Ctrl+C
stop_environment() {
  echo ">>> Останавливаем окружение"
  docker compose -f "$COMPOSE_FILE" down
}
trap stop_environment EXIT
trap 'exit 130' INT TERM

# Ждём, пока сервис начнёт отвечать. Скрипт работает на компьютере,
# поэтому здесь сервисы доступны по localhost
wait_for() {
  local name=$1 url=$2
  echo ">>> Ждём $name: $url"
  for _ in $(seq 1 60); do
    if curl -s -o /dev/null "$url"; then
      echo "    $name отвечает"
      return 0
    fi
    sleep 2
  done
  echo "❌ $name не ответил за 2 минуты"
  return 1
}

# Складываем числа из отчётов surefire: tests, failures, errors, skipped
count() {
  local attr=$1 dir=$2
  grep -ho "<testsuite [^>]*" "$dir"/TEST-*.xml 2>/dev/null \
    | grep -o " $attr=\"[0-9]*\"" | grep -o '[0-9]\+' \
    | awk '{ s += $1 } END { print s + 0 }'
}

echo ">>> Собираем образ с тестами"
docker build -t "$IMAGE_NAME" . || exit 1

echo ">>> Скачиваем образы браузеров, которых ещё нет"
for image in $(grep -o '"image": *"[^"]*"' "$BROWSERS_FILE" | cut -d'"' -f4); do
  if ! docker image inspect "$image" > /dev/null 2>&1; then
    echo "    $image"
    docker pull "$image" || exit 1
  fi
done

echo ">>> Поднимаем окружение"
docker compose -f "$COMPOSE_FILE" up -d || exit 1

wait_for "бэкенд" http://localhost:4111 || exit 1
wait_for "фронтенд" http://localhost:3000 || exit 1
wait_for "Selenoid" http://localhost:4444/status || exit 1

FAILED=0
for profile in $PROFILES; do
  out="$TEST_OUTPUT_DIR/$profile"
  mkdir -p "$out/logs" "$out/results" "$out/report"

  echo ">>> Запускаем $profile тесты"
  if [ "$profile" = "ui" ]; then
    echo "    Браузеры можно смотреть в Selenoid UI: http://localhost:6567"
  fi

  # -p 8090:8090 - порт мока Fraud Service, к нему обращается бэкенд
  docker run --rm \
    -p 8090:8090 \
    -v "$out/logs":/app/logs \
    -v "$out/results":/app/target/surefire-reports \
    -v "$out/report":/app/target/site \
    -e TEST_PROFILE="$profile" \
    -e APIBASEURL="$APIBASEURL" \
    -e UIBASEURL="$UIBASEURL" \
    -e SELENOID_URL="$SELENOID_URL" \
    -e SELENOID_UI_URL="$SELENOID_UI_URL" \
    -e UIREMOTE="$SELENOID_URL/wd/hub" \
    -e DB_URL="$DB_URL" \
    "$IMAGE_NAME"

  tests=$(count tests "$out/results")
  failures=$(count failures "$out/results")
  errors=$(count errors "$out/results")
  skipped=$(count skipped "$out/results")
  echo "    Итог $profile: всего $tests, упало $((failures + errors)), пропущено $skipped"
  echo "    Лог: $out/logs/run.log"
  echo "    Репорт: $out/report"

  if [ "$tests" -eq 0 ] || [ $((failures + errors)) -gt 0 ]; then
    FAILED=1
  fi
done

if [ "$FAILED" -eq 0 ]; then
  echo ">>> Все тесты прошли"
else
  echo "❌ Есть упавшие тесты, подробности в логах выше"
fi

exit "$FAILED"
