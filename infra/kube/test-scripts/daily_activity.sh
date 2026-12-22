#!/bin/bash

# Создаёт пользователей, счета, пополнения и переводы, чтобы в метриках появились данные

API_URL="${API_URL:-http://localhost:3000/api/v1}"
PAUSE="${PAUSE:-20}" # пауза между этапами, чтобы на графиках были видны ступеньки
TRANSFERS="${TRANSFERS:-50}"
ADMIN_AUTH="admin:admin"

SUCCESS=0
FAIL=0

# Отправляет POST-запрос: ответ кладёт в BODY, код в CODE
post() {
  local auth="$1" path="$2" data="$3" response
  response=$(curl -s -m 10 -w '\n%{http_code}' -X POST "$API_URL$path" \
    -u "$auth" -H "Content-Type: application/json" -d "$data")
  CODE="${response##*$'\n'}"
  BODY="${response%$'\n'*}"
  case "$CODE" in
    2*) SUCCESS=$((SUCCESS + 1)) ;;
    *) FAIL=$((FAIL + 1)); echo "❌ POST $path: HTTP $CODE $BODY" ;;
  esac
}

AUTHS=()    # логин:пароль
ACCOUNTS=() # id счёта пользователя с тем же номером

USER_COUNT=$((RANDOM % 5 + 3)) # от 3 до 7
echo "👤 Создаём пользователей: $USER_COUNT"
for ((i = 0; i < USER_COUNT; i++)); do
  name="user$(LC_ALL=C tr -dc 'a-z0-9' < /dev/urandom | head -c 8)"
  password="Pass1$name!"
  post "$ADMIN_AUTH" /admin/users "{\"username\":\"$name\",\"password\":\"$password\",\"role\":\"USER\"}"
  [ "$CODE" = 201 ] && AUTHS+=("$name:$password")
done

if [ "${#AUTHS[@]}" -lt 2 ]; then
  echo "Нужно хотя бы 2 пользователя. Проверь, что проброшен порт сайта: $API_URL"
  exit 1
fi

sleep "$PAUSE"
echo "🏦 Открываем счета"
for ((i = 0; i < ${#AUTHS[@]}; i++)); do
  post "${AUTHS[$i]}" /accounts ""
  ACCOUNTS[$i]=$(echo "$BODY" | jq -r .id)
done

sleep "$PAUSE"
echo "💸 Делаем пополнения и переводы: $TRANSFERS"
for ((t = 0; t < TRANSFERS; t++)); do
  from=$((RANDOM % ${#AUTHS[@]}))
  to=$(((from + 1 + RANDOM % (${#AUTHS[@]} - 1)) % ${#AUTHS[@]})) # всегда другой пользователь
  post "${AUTHS[$from]}" /accounts/deposit "{\"accountId\":${ACCOUNTS[$from]},\"amount\":100}"
  post "${AUTHS[$from]}" /accounts/transfer \
    "{\"senderAccountId\":${ACCOUNTS[$from]},\"receiverAccountId\":${ACCOUNTS[$to]},\"amount\":50}"
done

echo "-----------------------------------"
echo "✅ Успешных запросов: $SUCCESS"
echo "❌ Неуспешных запросов: $FAIL"
