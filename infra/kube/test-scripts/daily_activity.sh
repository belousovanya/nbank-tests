#!/bin/bash

# Имитирует рабочий день банка: 1 «час» = HOUR секунд.
# Часть запросов специально ошибочная, чтобы в метриках и логах были и успехи, и ошибки.

API_URL="${API_URL:-http://localhost:3000/api/v1}"
HOURS="${HOURS:-8}"           # сколько «часов» в рабочем дне
HOUR="${HOUR:-60}"            # пауза после каждого «часа», секунд
TRANSFERS="${TRANSFERS:-12}"  # обычных переводов в «час»
ERROR_HOUR="${ERROR_HOUR:-5}" # «час», в который будет всплеск ошибок
ADMIN_AUTH="admin:admin"

SUCCESS=0
EXPECTED_ERRORS=0
UNEXPECTED=0

# call <логин:пароль> <метод> <путь> <тело> <ожидаемый код>: ответ кладёт в BODY
call() {
  local auth="$1" method="$2" path="$3" data="$4" expected="$5" response code
  response=$(curl -s -m 10 -w '\n%{http_code}' -X "$method" "$API_URL$path" \
    -u "$auth" -H "Content-Type: application/json" -d "$data")
  code="${response##*$'\n'}"
  BODY="${response%$'\n'*}"
  if [ "$code" != "$expected" ]; then
    UNEXPECTED=$((UNEXPECTED + 1))
    echo "❌ $method $path: ждали $expected, получили $code $BODY"
    return 1
  fi
  case "$code" in
    2*) SUCCESS=$((SUCCESS + 1)) ;;
    *) EXPECTED_ERRORS=$((EXPECTED_ERRORS + 1)) ;;
  esac
}

NAMES=()    # логины
AUTHS=()    # логин:пароль
ACCOUNTS=() # id счетов

# Случайный пользователь в PICKED: первые в списке выбираются чаще, как самые активные клиенты
pick() {
  local a=$((RANDOM % ${#NAMES[@]})) b=$((RANDOM % ${#NAMES[@]}))
  PICKED=$((a < b ? a : b))
}

random_name() { echo "user$(LC_ALL=C tr -dc 'a-z0-9' < /dev/urandom | head -c 8)"; }

create_user() { # <логин> <ожидаемый код>
  call "$ADMIN_AUTH" POST /admin/users \
    "{\"username\":\"$1\",\"password\":\"Pass1$1!\",\"role\":\"USER\"}" "$2"
}

login() { # <номер пользователя> <пароль> <ожидаемый код>
  call "${AUTHS[$1]}" POST /auth/login "{\"username\":\"${NAMES[$1]}\",\"password\":\"$2\"}" "$3"
}

deposit() { # <номер пользователя> <сумма>
  call "${AUTHS[$1]}" POST /accounts/deposit "{\"accountId\":${ACCOUNTS[$1]},\"amount\":$2}" 200
}

transfer() { # <номер отправителя> <счёт отправителя> <счёт получателя> <сумма> <ожидаемый код>
  call "${AUTHS[$1]}" POST /accounts/transfer \
    "{\"senderAccountId\":$2,\"receiverAccountId\":$3,\"amount\":$4}" "$5"
}

# Ошибочный перевод: одна из четырёх причин по очереди
FAILED_KIND=0
failed_transfer() {
  local from to
  pick; from=$PICKED
  to=$(((from + 1) % ${#NAMES[@]}))
  case $((FAILED_KIND % 4)) in
    0) transfer "$from" "${ACCOUNTS[$from]}" "${ACCOUNTS[$to]}" 9999 400 ;;  # не хватает денег
    1) transfer "$from" "${ACCOUNTS[$from]}" "${ACCOUNTS[$to]}" 20000 400 ;; # больше лимита
    2) transfer "$from" "${ACCOUNTS[$from]}" 99999999 10 400 ;;              # нет такого счёта
    3) transfer "$from" "${ACCOUNTS[$to]}" "${ACCOUNTS[$from]}" 10 403 ;;    # чужой счёт
  esac
  FAILED_KIND=$((FAILED_KIND + 1))
}

USER_COUNT=$((RANDOM % 4 + 5)) # от 5 до 8
echo "👤 Создаём пользователей: $USER_COUNT"
for ((i = 0; i < USER_COUNT; i++)); do
  name=$(random_name)
  create_user "$name" 201 || continue
  call "$name:Pass1$name!" POST /accounts "" 201 || continue
  NAMES+=("$name")
  AUTHS+=("$name:Pass1$name!")
  ACCOUNTS+=("$(echo "$BODY" | jq -r .id)")
done

if [ "${#NAMES[@]}" -lt 2 ]; then
  echo "Нужно хотя бы 2 пользователя. Проверь, что проброшен порт сайта: $API_URL"
  exit 1
fi

echo "📄 Пополняем счета и смотрим транзакции"
for ((i = 0; i < ${#NAMES[@]}; i++)); do
  deposit "$i" 1000
  # Только до переводов: после перевода этот запрос отвечает 500 (баг приложения)
  call "${AUTHS[$i]}" GET "/accounts/${ACCOUNTS[$i]}/transactions" "" 200
done

for ((h = 1; h <= HOURS; h++)); do
  echo "🕐 Час $h из $HOURS ($(date +%H:%M:%S))"

  for ((n = 0; n < 5; n++)); do
    pick; login "$PICKED" "Pass1${NAMES[$PICKED]}!" 200
    call "${AUTHS[$PICKED]}" GET /customer/profile "" 200
  done
  pick; login "$PICKED" "Wrong1password!" 401
  pick; call "${AUTHS[$PICKED]}" PUT /customer/profile '{"name":"Anna Test"}' 200
  pick; call "${AUTHS[$PICKED]}" GET /customer/accounts "" 200
  call "$ADMIN_AUTH" GET /admin/users "" 200

  for ((t = 0; t < TRANSFERS; t++)); do
    pick; from=$PICKED
    to=$(((from + 1 + RANDOM % (${#NAMES[@]} - 1)) % ${#NAMES[@]})) # всегда другой пользователь
    amount=$((RANDOM % 100 + 1))
    deposit "$from" "$amount" # чтобы денег точно хватило
    transfer "$from" "${ACCOUNTS[$from]}" "${ACCOUNTS[$to]}" "$amount" 200
  done

  failures=1
  if [ "$h" -eq "$ERROR_HOUR" ]; then
    failures=16
    echo "💥 Всплеск ошибок"
    for ((n = 0; n < 4; n++)); do create_user "${NAMES[0]}" 400; done # логин уже занят
  fi
  for ((n = 0; n < failures; n++)); do failed_transfer; done

  [ "$h" -lt "$HOURS" ] && sleep "$HOUR"
done

echo "🗑 Создаём и удаляем двух временных пользователей"
for ((n = 0; n < 2; n++)); do
  create_user "$(random_name)" 201 || continue
  call "$ADMIN_AUTH" DELETE "/admin/users/$(echo "$BODY" | jq -r .id)" "" 200
done

echo "-----------------------------------"
echo "✅ Успешных запросов: $SUCCESS"
echo "⚠️ Ошибочных, как задумано: $EXPECTED_ERRORS"
echo "❌ Неожиданных ответов: $UNEXPECTED"
