# NBank в Kubernetes

Приложение разворачивается в Minikube с помощью Helm-чарта `nbank-chart`.

## Запуск

```bash
./infra/kube/restart_kube.sh
```

## Сервисы и порты

| Сервис | Назначение | Тип | Порт внутри кластера | NodePort | Порт на localhost |
|---|---|---|---|---|---|
| backend | API банка | NodePort | 4111 | 31085 | 4111 |
| nginx | Вход на сайт | NodePort | 80 | 30114 | 3000 |
| frontend | Страницы сайта | ClusterIP | 80 | нет | через nginx |
| postgres | База данных | ClusterIP | 5432 | нет | нет |
| selenoid | Запуск браузеров для UI-тестов | NodePort | 4444 | 31462 | 4444 |
| selenoid-ui | Просмотр сессий Selenoid | NodePort | 8080 | 30995 | 8081 |

NodePort Kubernetes назначает сам, поэтому после переустановки чарта он может измениться.
Порт на localhost открывается через `kubectl port-forward`.

## Поды и сервисы

Вывод `kubectl get pods,svc`:

```
NAME                              READY   STATUS    RESTARTS      AGE
pod/backend-5f98996-6bdkm         1/1     Running   1 (73s ago)   12m
pod/frontend-7cfc5f9778-qr6fv     1/1     Running   2 (73s ago)   49m
pod/nginx-695fcdcd7c-bjftg        1/1     Running   4 (54s ago)   49m
pod/postgres-65f4f849b5-jdzl7     1/1     Running   1 (73s ago)   13m
pod/selenoid-76cf974b8-snb7s      1/1     Running   2 (73s ago)   49m
pod/selenoid-ui-c6b89cf9f-xhvht   1/1     Running   2 (63s ago)   49m

NAME                  TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)          AGE
service/backend       NodePort    10.104.52.3     <none>        4111:31085/TCP   49m
service/frontend      ClusterIP   10.107.39.178   <none>        80/TCP           49m
service/kubernetes    ClusterIP   10.96.0.1       <none>        443/TCP          76m
service/nginx         NodePort    10.108.216.14   <none>        80:30114/TCP     49m
service/postgres      ClusterIP   10.106.237.22   <none>        5432/TCP         49m
service/selenoid      NodePort    10.108.79.218   <none>        4444:31462/TCP   49m
service/selenoid-ui   NodePort    10.107.15.42    <none>        8080:30995/TCP   49m
```

Перезапуски в колонке `RESTARTS` появились после перезапуска кластера: поды восстановились сами.

## Логи

Команда: `kubectl logs deployment/<имя сервиса>`

| Сервис | Строка в логах | Что подтверждает |
|---|---|---|
| backend | `Started BankApplication in 6.095 seconds` | Приложение запустилось |
| nginx | `POST /api/v1/auth/login HTTP/1.1" 200` | Запросы доходят до бэкенда, вход работает |
| frontend | `GET /index.html HTTP/1.1" 200` | Страница сайта отдаётся |
| postgres | `database system is ready to accept connections` | База принимает подключения |
| selenoid | `Listening on :4444` | Selenoid ждёт тесты |
| selenoid-ui | `Listening on :8080` | Интерфейс запущен |

Ошибок в логах сервисов нет

## ConfigMap и секреты

ConfigMap хранят файлы с настройками, поды подключают их как тома.

| ConfigMap | Файл | Кто использует | Зачем |
|---|---|---|---|
| `selenoid-config` | `browsers.json` | selenoid | Список браузеров и их образов |
| `nginx-conf` | `nginx.conf` | nginx | Маршруты: `/api/` на backend, остальное на frontend |
| `postgres-init` | `01-init-db.sql` | postgres | Создание таблиц при первом запуске базы |

Секрет `postgres-credentials` хранит логин (`username`) и пароль (`password`) базы.
Backend и postgres получают их как переменные окружения через `secretKeyRef`.

ConfigMap и секрет создаёт скрипт `restart_kube.sh` до установки чарта.

## Масштабирование

Увеличили количество копий backend с 1 до 3:

```bash
kubectl scale deployment/backend --replicas=3
kubectl get pods -l app=backend
```

```
NAME                    READY   STATUS    RESTARTS   AGE
backend-5f98996-6bdkm   1/1     Running   0          2m25s
backend-5f98996-9mdvh   1/1     Running   0          25s
backend-5f98996-d98wx   1/1     Running   0          25s
```

Service `backend` направляет запросы на все три пода:
30 запросов через сайт вернули `200`, новые записи появились в логах каждого пода.

Возврат к одной копии: `kubectl scale deployment/backend --replicas=1`.

## Проверка доступа

После проброса портов:

- http://localhost:3000: сайт открывается, вход под `admin` работает
- http://localhost:8081: Selenoid UI подключён к Selenoid, видны Chrome, Firefox и Opera