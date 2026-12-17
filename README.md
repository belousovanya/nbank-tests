# nbank-tests

API- и UI-автотесты для NBank.

## Запуск

```bash
docker compose -f infra/docker_compose/docker-compose.yml up -d
mvn test -Dtest='iteration*/api/*Test'
```

Образ банка: `nobugsme/nbank:with_fraud_check_with_transfer_fix`.

## Известные баги бэкенда

Тесты на эти баги отключены: `@Disabled` пропускает тест, `@Bug` описывает проблему. После исправления бэкенда обе аннотации нужно убрать.

| № | Что сломано | Отключённый тест |
|---|---|---|
| 1 | Перевод проходит, хотя Fraud Service требует доп. верификацию | `TransferWithFraudCheckTest.transferRequiresVerificationByFlag` |
| 2 | Банк не прерывает ожидание ответа Fraud Service | `TransferWithFraudCheckTest.transferGoesToManualReviewOnFraudServiceTimeout` |
| 3 | Новое имя пользователя не сохраняется | `iteration2.api.ChangeUserNameTest` (весь класс) |
| 4 | Депозит больше 5000 принимается | `iteration2.api.DepositTest.userCanNotDepositMoreThanMaxAmount` |
| 5 | Перевод больше 10000 проходит | `iteration2.api.TransferMoneyTest.userCannotTransferMoreThanMaxAmount` |

### 1. Перевод проходит, хотя Fraud Service требует доп. верификацию

- **Запрос:** `POST /api/v1/accounts/transfer-with-fraud-check`
- **Условие:** Fraud Service отвечает `decision=APPROVED`, `additionalVerificationRequired=true`
- **Ожидаем:** `status=VERIFICATION_REQUIRED`, деньги остаются у отправителя
- **Получаем:** `status=APPROVED`, `requiresVerification=true`, деньги переведены

### 2. Банк не прерывает ожидание ответа Fraud Service

- **Запрос:** `POST /api/v1/accounts/transfer-with-fraud-check`
- **Условие:** Fraud Service отвечает через 60 секунд
- **Ожидаем:** `status=MANUAL_REVIEW_REQUIRED`, деньги остаются у отправителя
- **Получаем:** банк ждёт все 60 секунд, затем `status=APPROVED`, деньги переведены

### 3. Новое имя пользователя не сохраняется

- **Запрос:** `PUT /api/v1/customer/profile`, затем `GET /api/v1/customer/profile`
- **Ожидаем:** `GET` возвращает новое имя
- **Получаем:** `PUT` отвечает 200 и `Profile updated successfully`, но `GET` возвращает `name=null`
- **Примечание:** в образе `with_database_with_fix` имя сохраняется

### 4. Депозит больше 5000 принимается

- **Запрос:** `POST /api/v1/accounts/deposit` с суммой 5000.01
- **Ожидаем:** 400, баланс не меняется
- **Получаем:** 200, деньги зачислены

### 5. Перевод больше 10000 проходит

- **Запрос:** `POST /api/v1/accounts/transfer` с суммой 10000.01
- **Ожидаем:** 400, балансы не меняются
- **Получаем:** 200, деньги переведены

Баги 1–3 найдены на текущем образе, баги 4 и 5 — на более ранней версии банка.
