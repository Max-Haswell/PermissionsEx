# Конфигурация PermissionsEx

Файл `plugins/PermissionsEx/config.yml` — настройки **самого PermissionsEx**. Он определяет, где хранятся пользователи и группы, какой backend использовать и как работает плагин.

## Файловый backend — настройки по умолчанию

```yaml
# Проверять ли наличие новых стабильных версий PermissionsEx через GitHub.
# Проверка только отправляет уведомление операторам и не скачивает/не устанавливает JAR.
update-check: true

multiserver:
  # Подключать интеграцию с NetEvents, если этот необязательный плагин установлен.
  use-netevents: true
  # Список серверных тегов. В текущей версии PermissionsEx значение читается,
  # но не используется остальным кодом; обычно оставьте пустым.
  server-tags: []

permissions:
  # Подробный диагностический вывод проверки прав.
  debug: false
  # Разрешать ли операторам (OP) права по умолчанию, если правило явно не задано.
  allowOps: false
  # При добавлении группы помещать её в конец списка родителей пользователя,
  # а не в начало. Это может менять порядок наследования.
  user-add-groups-last: false
  # Сохранять в данных пользователя время последнего входа и выхода.
  log-players: false
  # Создавать постоянную запись пользователя при первом обращении к нему.
  createUserRecords: false
  # Сохранять вычисленную группу по умолчанию в записи нового пользователя.
  save-default-group: false
  # Имя backend-раздела ниже, который будет использоваться при запуске.
  backend: file
  informplayers:
    # Сообщать онлайн-игрокам об изменениях прав, выполненных командами PEX.
    changes: false
  # Базовая папка хранилища PEX. Относительный путь считается от папки сервера.
  basedir: plugins/PermissionsEx
  backends:
    file:
      # Тип backend. Для обычного YAML-хранилища указывается file.
      type: file
      # Имя файла пользователей и групп, относительно basedir.
      # При значениях ниже полный путь обычно будет
      # plugins/PermissionsEx/permissions.yml.
      file: permissions.yml
```

### Что означают `basedir`, `backends` и `file`

`permissions.backend: file` выбирает раздел `permissions.backends.file`. Его параметр `type: file` включает файловое хранилище, а `file: permissions.yml` задаёт имя файла данных. Поэтому в примере PEX хранит группы и пользователей в `plugins/PermissionsEx/permissions.yml`.

Это **не** путь к `commands.yml` и не настройка `permissions-file` из корневого `bukkit.yml`.

- `commands.yml` — конфигурация Bukkit для переопределения команд и алиасов.
- `bukkit.yml` → `permissions-file` — файл для встроенной системы описаний/прав Bukkit.
- `plugins/PermissionsEx/config.yml` — конфигурация PermissionsEx.
- `plugins/PermissionsEx/permissions.yml` — данные пользователей и групп PermissionsEx.

Названия `permissions.yml` могут совпадать, но это разные файлы в разных местах и они не настраивают друг друга. Параметр `permissions-file` в `bukkit.yml` не перенаправляет файловый backend PermissionsEx.

## Подключение к MySQL

Чтобы использовать базу данных, укажите `backend: sql` и добавьте раздел `sql` в `permissions.backends`. Оставьте текущий `file`-раздел, если хотите сохранить его настройки для возможного импорта, но активным будет только backend, указанный в `permissions.backend`.

```yaml
permissions:
  backend: sql
  basedir: plugins/PermissionsEx
  backends:
    # Неактивное файловое хранилище можно оставить для импорта данных.
    file:
      type: file
      file: permissions.yml

    # Активное SQL-хранилище.
    sql:
      type: sql
      # Backend добавит префикс jdbc:; итоговый JDBC URL будет
      # jdbc:mysql://127.0.0.1:3306/permissionsex
      uri: "mysql://127.0.0.1:3306/permissionsex"
      user: "pex"
      password: "ЗАМЕНИТЕ_НА_ПАРОЛЬ"
```

Перед запуском создайте базу данных `permissionsex` и пользователя `pex`, которому выданы права на эту базу. Плагин создаёт необходимые таблицы и выполняет миграции схемы при подключении. MySQL JDBC-драйвер в этот проект не включён: он должен быть доступен серверу/плагину во время выполнения. Сделайте резервную копию данных перед переключением backend’а.

Изменение `permissions.backend` само по себе **не переносит** данные из `permissions.yml` в SQL. Для переноса настройте оба backend’а, сделайте резервную копию, переключите активный backend на `sql`, затем выполните `/pex import file`: команда загружает данные из указанного backend’а в текущий активный backend. Она требует право `permissions.dump`.

> В приложенном конфиге присутствуют старые параметры `updater` и `alwaysUpdate`. Текущая версия их больше не использует и удаляет при загрузке. Для проверки обновлений используется `update-check`.
