#!/bin/bash
# Quality gate: падает, если доля полностью покрытых эндпоинтов API меньше порога.
#
# Запуск после сборки отчёта Swagger Coverage: ./check-api-coverage.sh [порог в процентах]

MIN_COVERAGE=${1:-50}
RESULTS=swagger-coverage-results.json

if [ ! -f "$RESULTS" ]; then
  echo "❌ Нет файла $RESULTS: отчёт Swagger Coverage не собрался"
  exit 1
fi

# full - эндпоинты, у которых покрыты все условия из Swagger: каждый статус-код, тело запроса, параметры.
# jq -e вернёт ошибку, если чисел в файле нет
if ! FULL=$(jq -e '.coverageOperationMap.counter.full' "$RESULTS") \
  || ! ALL=$(jq -e '.coverageOperationMap.counter.all' "$RESULTS") \
  || [ "$ALL" -eq 0 ]; then
  echo "❌ Не удалось прочитать покрытие из $RESULTS"
  exit 1
fi

COVERAGE=$(jq -n "$FULL * 1000 / $ALL | floor / 10")
echo "Покрытие API: $COVERAGE% ($FULL из $ALL эндпоинтов), минимум $MIN_COVERAGE%"

# Сравниваем без деления, чтобы округление не влияло на результат
if [ $((FULL * 100)) -lt $((MIN_COVERAGE * ALL)) ]; then
  echo "❌ Покрытие API ниже порога"
  exit 1
fi

echo "✅ Покрытие API в норме"
