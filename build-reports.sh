#!/bin/bash
# Раскладывает отчёты одного запуска по папкам сайта GitHub Pages:
#   test-report/<номер>/allure-report   - Allure с историей прошлых запусков
#   test-report/<номер>/swagger-coverage - покрытие API
#
# Запуск из корня проекта после тестов: ./build-reports.sh <номер запуска> <папка с веткой gh-pages> <адрес сайта>
set -e # остановиться на первой же ошибке

RUN_NUMBER=${1:?Укажи номер запуска}
SITE_DIR=${2:?Укажи папку с веткой gh-pages}
SITE_URL=${3:?Укажи адрес сайта}

ALLURE_RESULTS=target/allure-results
REPORT_PATH=test-report/$RUN_NUMBER
HISTORY_DIR=$SITE_DIR/last-history

echo ">>> Собираем Allure Report"
# Историю берём только с сайта
rm -rf "$ALLURE_RESULTS/history"
if [ -d "$HISTORY_DIR" ]; then
  cp -r "$HISTORY_DIR" "$ALLURE_RESULTS/history"
fi

# По этому файлу Allure ставит в историю номер запуска и ссылку на его отчёт
cat > "$ALLURE_RESULTS/executor.json" <<JSON
{
  "name": "GitHub Actions",
  "type": "github",
  "buildName": "Run tests #$RUN_NUMBER",
  "buildOrder": $RUN_NUMBER,
  "reportUrl": "$SITE_URL/$REPORT_PATH/allure-report/"
}
JSON

# Плагин только скачивает Allure. Отчёт собираем сами: allure:report затирает executor.json
./mvnw -B -q allure:install
.allure/allure-*/bin/allure generate --clean "$ALLURE_RESULTS" -o allure-report

echo ">>> Раскладываем отчёты в $SITE_DIR/$REPORT_PATH"
rm -rf "${SITE_DIR:?}/$REPORT_PATH" "$HISTORY_DIR"
mkdir -p "$SITE_DIR/$REPORT_PATH/swagger-coverage"
cp -r allure-report "$SITE_DIR/$REPORT_PATH/allure-report"
cp -r allure-report/history "$HISTORY_DIR"

# Главная страница сайта открывает последний Allure Report
echo "<meta http-equiv=\"refresh\" content=\"0; URL=$REPORT_PATH/allure-report/\">" > "$SITE_DIR/index.html"

# Копируем последним: если отчёта о покрытии нет, Allure всё равно опубликуется
cp swagger-coverage-report.html "$SITE_DIR/$REPORT_PATH/swagger-coverage/index.html"
