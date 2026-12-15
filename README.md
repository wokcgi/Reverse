REVERSE — Android-приложение для просмотра установленных приложений, анализа их разрешений и оценки рисков для конфиденциальности. Приложение позволяет просматривать результаты проверок, историю, управлять профилем и готовить запросы на удаление персональных данных из сторонних сервисов.

## 1. Возможности приложения

- Регистрация и вход через Firebase Authentication.
- Синхронизация данных авторизованного пользователя с PostgreSQL через backend.
- Получение списка установленных приложений Android.
- Просмотр сведений о приложении и его разрешениях.
- Проверка разрешений и определение уровня риска.
- Расчёт оценки конфиденциальности (privacy score).
- Сохранение результатов проверки и просмотр истории.
- Удаление истории проверок на сервере.
- Загрузка, получение и удаление фотографии профиля.
- Подготовка и сохранение запросов на удаление персональных данных.
- Настройка темы интерфейса и уведомлений.
- Напоминания и уведомления с использованием WorkManager.

## 2. Технологии

### Android-клиент

| Технология | Назначение |
|---|---|
| Kotlin | Основной язык приложения |
| Android SDK | Платформа Android |
| XML Layouts | Разметка экранов |
| ViewBinding | Доступ к элементам XML-разметки |
| AndroidX AppCompat / Core / Activity | Базовые компоненты Android |
| Material Components | UI-компоненты |
| ConstraintLayout | Построение интерфейсов |
| ViewModel и LiveData | Управление состоянием UI |
| Firebase Authentication | Регистрация и авторизация |
| Retrofit 2 + Gson | HTTP-запросы к backend и JSON |
| OkHttp | HTTP-клиент |
| WorkManager | Фоновые задачи и напоминания |
| Android Image Cropper | Обрезка изображения профиля |
| JUnit | Модульные тесты |
| Espresso / AndroidX Test | Инструменты UI-тестирования |

Версии библиотек и плагинов задаются в `gradle/libs.versions.toml` и `app/build.gradle.kts`. В текущем проекте указаны Android Gradle Plugin `9.4.1`, Firebase BoM `35.2.0`, Retrofit `2.11.0`, WorkManager `2.12.0` и Lifecycle `2.9.4`.

### Backend

- Python.
- FastAPI — HTTP API.
- Firebase Admin SDK — проверка Firebase ID token.
- PostgreSQL — хранение пользователей, проверок, разрешений, запросов на удаление и настроек.
- SQLAlchemy — подключение к PostgreSQL и выполнение SQL-запросов.
- psycopg — драйвер PostgreSQL.
- Pydantic — проверка входных JSON-моделей.
- python-dotenv — загрузка переменных окружения.

## 3. Быстрый запуск Android-приложения

### Требования

- Android Studio с поддержкой используемой версии Android Gradle Plugin.
- JDK 11 или совместимая JDK, требуемая установленной версией Android Gradle Plugin.
- Android SDK для `compileSdk 37`.
- Эмулятор или Android-устройство с Android 7.0 (API 24) или новее.
- Доступ к Firebase-проекту, если требуется авторизация.
- Запущенный backend, если используются серверные функции.

### Шаги

1. Откройте папку `Reverse` в Android Studio.
2. Настройте Firebase для своего проекта: добавьте корректный `app/google-services.json`. Этот файл намеренно не включён в текстовую выгрузку исходников, поскольку содержит конфигурацию конкретного Firebase-проекта.
3. Проверьте адрес backend в `app/src/main/java/com/example/reverse/RetrofitClient.kt`. Сейчас в архиве указан `http://192.168.1.21:8000/`. Для другого компьютера или сети замените его на доступный адрес сервера. Для Android Emulator адрес хоста обычно отличается от адреса физического устройства.
4. Запустите backend и PostgreSQL, если нужны функции синхронизации, истории, аватара и запросов на удаление.
5. Дождитесь Gradle Sync.
6. Выберите эмулятор или подключённое устройство и нажмите **Run**.

### Сборка APK

В Android Studio: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

Либо из корня проекта в терминале:

```bash
./gradlew assembleDebug
```

В Windows:

```bat
gradlew.bat assembleDebug
```

Собранный APK обычно находится в `app/build/outputs/apk/debug/`.

## 4. Конфигурация backend

В предоставленном Python-коде backend использует переменные окружения:

```env
FIREBASE_CREDENTIALS=firebase-service-account.json
DB_USER=postgres
DB_PASSWORD=your_password
DB_HOST=localhost
DB_PORT=5432
DB_NAME=reverse_db
```

`FIREBASE_CREDENTIALS` указывает на JSON-файл сервисного аккаунта Firebase Admin SDK. Не добавляйте сервисный аккаунт, пароли и реальные секреты в GitHub.

Для запуска backend (если исходники backend размещены отдельно) типовая последовательность выглядит так:

```bash
python -m venv .venv
# Windows:
.venv\Scripts\activate
# macOS/Linux:
source .venv/bin/activate

pip install fastapi uvicorn sqlalchemy "psycopg[binary]" firebase-admin python-dotenv python-multipart
uvicorn main:app --host 0.0.0.0 --port 8000
```

Команда предполагает, что файл приложения называется `main.py`, зависимости установлены, PostgreSQL доступен, а переменные окружения и Firebase credentials настроены. Сам backend-код отсутствует, поэтому эта команда является инструкцией по запуску предоставленного FastAPI-фрагмента, а не проверенным сценарием сборки backend из архива.

## 5. Структура проекта Android

```text
Reverse/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/reverse/
│       │   │   ├── *Activity.kt
│       │   │   ├── ApiService.kt
│       │   │   ├── RetrofitClient.kt
│       │   │   ├── ThemeManager.kt
│       │   │   ├── NotificationHelper.kt
│       │   │   ├── ReminderScheduler.kt
│       │   │   ├── ReminderWorker.kt
│       │   │   ├── data/
│       │   │   │   ├── AppScanner.kt
│       │   │   │   ├── InstalledApp.kt
│       │   │   │   ├── PermissionChecker.kt
│       │   │   │   ├── model/
│       │   │   │   └── repository/
│       │   │   ├── logic/
│       │   │   └── ui/
│       │   │       ├── appdetails/
│       │   │       ├── apps/
│       │   │       ├── auth/
│       │   │       ├── history/
│       │   │       ├── home/
│       │   │       └── profile/
│       │   ├── res/
│       │   │   ├── drawable/
│       │   │   ├── drawable-night/
│       │   │   ├── layout/
│       │   │   ├── mipmap-*/
│       │   │   ├── values/
│       │   │   ├── values-night/
│       │   │   └── xml/
│       │   └── keepRules/
│       ├── test/
│       └── androidTest/
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

### Основные компоненты

- `AuthActivity`, `LoginActivity`, `RegisterActivity` — вход и регистрация.
- `MainActivity` — главный экран.
- `AppsActivity`, `CatalogActivity`, `AppDetailsActivity` — каталог установленных приложений и экран сведений.
- `HistoryActivity` — история проверок.
- `ProfileActivity`, `AvatarCropActivity` — профиль и обработка фотографии.
- `AuthorActivity` — экран информации об авторе.
- `data/AppScanner.kt` — получение установленных приложений.
- `data/PermissionChecker.kt` — работа с разрешениями.
- `logic/PrivacyRiskLevel.kt`, `logic/PrivacyScoreCalculator.kt` — логика уровней риска и расчёта оценки.
- `data/repository/` — слой получения и сохранения данных.
- `ui/*ViewModel.kt` — состояние и логика представления для экранов.
- `ApiService.kt` — описание HTTP-методов backend.
- `RetrofitClient.kt` — настройка Retrofit и базового URL.
- `ThemeManager.kt` — управление темой.
- `ReminderScheduler.kt`, `ReminderWorker.kt`, `NotificationHelper.kt` — планирование и показ напоминаний.

## 6. Архитектура

Android-клиент организован по принципу разделения UI, ViewModel, репозиториев и источников данных. Для экранов используются Activity и XML-разметка с ViewBinding. ViewModel предоставляет состояние через LiveData, а репозитории инкапсулируют работу с локальными данными, Firebase и HTTP API.

![Архитектура приложения](diagrams/architecture.png)

### Поток авторизации и запросов

1. Пользователь регистрируется или входит через Firebase Authentication.
2. Android-клиент получает Firebase ID token.
3. При обращении к защищённым API клиент передаёт заголовок `Authorization: Bearer <Firebase ID token>`.
4. Backend проверяет токен через Firebase Admin SDK.
5. Backend использует UID из проверенного токена как идентификатор пользователя.
6. SQL-запросы выполняются с фильтрацией по UID авторизованного пользователя.

### Поток проверки приложения

1. Android-клиент получает сведения об установленных приложениях.
2. Компонент проверки собирает разрешения и их состояние.
3. Логика приложения определяет уровень риска и рассчитывает `privacy_score` для проверки типа `privacy`.
4. Результат отправляется в `POST /checks`.
5. Backend создаёт запись в `app_checks` и, если передан список разрешений, связанные записи в `app_permissions`.
6. История загружается через `GET /checks`.

## 7. База данных PostgreSQL

Для хранения данных приложения REVERSE используется реляционная система управления базами данных PostgreSQL. Имя базы данных — `reverse_db`.

В базе данных используются пять основных таблиц:

| Таблица | Назначение |
|---|---|
| `users` | Хранение информации о пользователях, их учётных данных и фотографиях профиля |
| `app_checks` | Хранение результатов проверок установленных приложений |
| `app_permissions` | Хранение сведений о разрешениях приложений и уровнях их риска |
| `deletion_requests` | Хранение подготовленных запросов на удаление персональных данных |
| `user_settings` | Хранение пользовательских настроек, включая тему интерфейса и состояние уведомлений |

### 7.1. Структура таблиц

Далее приведено описание назначения таблиц, их основных полей и взаимосвязей.

#### `users`

| Поле | Назначение |
|---|---|
| `firebase_uid` | UID пользователя Firebase; используется backend как идентификатор пользователя |
| `email` | Электронная почта |
| `name` | Имя пользователя |
| `created_at` | Дата создания записи |
| `avatar_data` | Бинарные данные фотографии профиля; поле используется backend |
| `avatar_content_type` | MIME-тип фотографии; поле используется backend |

#### `app_checks`

| Поле | Назначение |
|---|---|
| `id` | Идентификатор проверки |
| `user_id` | UID владельца проверки |
| `package_name` | Имя пакета Android-приложения |
| `app_name` | Отображаемое название приложения |
| `privacy_score` | Оценка конфиденциальности; может быть `NULL` |
| `check_type` | Тип проверки: `privacy` или `permissions` |
| `checked_at` | Дата и время выполнения проверки |

Одна запись соответствует одной проверке конкретного приложения пользователем.

#### `app_permissions`

| Поле | Назначение |
|---|---|
| `id` | Идентификатор записи о разрешении |
| `check_id` | Идентификатор проверки из `app_checks` |
| `permission_name` | Полное имя Android-разрешения |
| `is_granted` | Выдано ли разрешение |
| `risk_level` | Уровень риска, например `high` или `normal` |

Связь: одна проверка (`app_checks`) может содержать много записей разрешений (`app_permissions`). Backend получает `check_id` созданной проверки и записывает разрешения с этим значением.

#### `deletion_requests`

| Поле | Назначение |
|---|---|
| `id` | Идентификатор запроса |
| `user_id` | UID пользователя, создавшего запрос |
| `service_name` | Название сервиса или приложения |
| `request_text` | Текст подготовленного обращения |
| `status` | Статус запроса; при создании backend устанавливает `prepared` |
| `created_at` | Дата и время создания |

Таблица хранит подготовленные обращения. Само сохранение записи не означает, что обращение автоматически отправлено стороннему сервису или что данные уже удалены.

#### `user_settings`

| Поле | Назначение |
|---|---|
| `id` | Идентификатор записи |
| `user_id` | Пользователь, к которому относятся настройки |
| `notifications_enabled` | Признак включённых уведомлений |
| `theme` | Выбранная тема интерфейса |

### 7.2. Связи таблиц

Связи ниже следуют из использования `user_id` и `check_id` в SQL-запросах backend и из структуры данных. Точный DDL с `FOREIGN KEY`, `ON DELETE` и индексами в материалах не предоставлен.

![Диаграмма базы данных](diagrams/database_diagram.png)

Обозначения `PK` и `FK` на диаграмме отражают предполагаемые ключи по использованию таблиц в backend. Перед использованием диаграммы как точной физической схемы БД следует сверить её с `CREATE TABLE` / `\d+ table_name` в PostgreSQL.

### 7.3. Примеры запросов к БД

Получение истории конкретного пользователя:

```sql
SELECT
    c.id,
    c.app_name,
    c.package_name,
    c.privacy_score,
    c.check_type,
    c.checked_at,
    COUNT(p.id)::INTEGER AS permissions_count
FROM app_checks c
LEFT JOIN app_permissions p ON c.id = p.check_id
WHERE c.user_id = :user_id
GROUP BY c.id
ORDER BY c.checked_at DESC;
```

Удаление истории конкретного пользователя:

```sql
DELETE FROM app_checks
WHERE user_id = :user_id;
```

## 8. Backend API

Все защищённые методы используют Firebase ID token в заголовке:

```http
Authorization: Bearer <FIREBASE_ID_TOKEN>
```

Backend проверяет токен, наличие email и признак подтверждённой почты. UID берётся из проверенного токена, а не из тела запроса.

Базовый адрес API задаётся на Android-стороне в `RetrofitClient.kt`. В текущем архиве это `http://192.168.1.21:8000/`.

### 8.1. Служебные методы

| Метод | Путь | Назначение |
|---|---|---|
| `GET` | `/` | Проверка доступности API |
| `GET` | `/health` | Проверка состояния сервера |
| `GET` | `/db-check` | Проверка подключения к PostgreSQL |
| `GET` | `/firebase-check` | Проверка Firebase Admin SDK |

### 8.2. Авторизация и пользователь

`POST /auth/sync`

Синхронизирует авторизованного пользователя с таблицей `users`. Если `firebase_uid` уже существует, обновляет email и при наличии новое имя.

Пример запроса:

```http
POST /auth/sync
Authorization: Bearer <FIREBASE_ID_TOKEN>
```

Пример ответа:

```json
{
  "status": "OK",
  "message": "Пользователь сохранён в PostgreSQL",
  "email": "user@example.com"
}
```

### 8.3. Проверки приложений

`POST /checks`

Сохраняет результат проверки и переданные разрешения.

Пример тела запроса:

```json
{
  "package_name": "com.example.android.apis",
  "app_name": "API Demos",
  "privacy_score": 100,
  "check_type": "privacy",
  "permissions": [
    {
      "permission_name": "android.permission.CAMERA",
      "is_granted": false,
      "risk_level": "high"
    },
    {
      "permission_name": "android.permission.INTERNET",
      "is_granted": true,
      "risk_level": "normal"
    }
  ]
}
```

Допустимые значения `check_type`, проверяемые backend: `privacy` и `permissions`. Если `privacy_score` передан, он должен находиться в диапазоне от 0 до 100. Для проверки типа `permissions` оценка может быть `null`.

Пример ответа:

```json
{
  "status": "OK",
  "message": "Результат проверки сохранён",
  "check_id": 64
}
```

`GET /checks`

Возвращает историю проверок текущего пользователя. В ответе присутствуют `id`, `app_name`, `package_name`, `privacy_score`, `check_type`, `checked_at` и `permissions_count`.

`DELETE /checks`

Удаляет записи `app_checks` текущего пользователя.

### 8.4. Запросы на удаление данных

`POST /deletion-requests`

Сохраняет текст обращения для сервиса.

Пример тела:

```json
{
  "service_name": "API Demos",
  "request_text": "Прошу удалить мои персональные данные..."
}
```

При сохранении backend присваивает статус `prepared`.

### 8.5. Фотография профиля

| Метод | Путь | Назначение |
|---|---|---|
| `POST` | `/profile/avatar` | Загрузка изображения через multipart/form-data |
| `GET` | `/profile/avatar` | Получение изображения |
| `DELETE` | `/profile/avatar` | Удаление изображения |

Backend принимает JPEG, PNG и WEBP размером не более 5 МБ. Тип содержимого и сигнатура файла проверяются перед сохранением. Изображение хранится в полях `users.avatar_data` и `users.avatar_content_type`.

Пример загрузки:

```bash
curl -X POST "http://localhost:8000/profile/avatar" \
  -H "Authorization: Bearer <FIREBASE_ID_TOKEN>" \
  -F "file=@avatar.png"
```

## 9. Тестирование

В проекте присутствуют:

- `app/src/test/java/com/example/reverse/ExampleUnitTest.kt`
- `app/src/test/java/com/example/reverse/PrivacyLogicTest.kt`
- `app/src/androidTest/java/com/example/reverse/ExampleInstrumentedTest.kt`

Запуск модульных тестов:

```bash
./gradlew test
```

Запуск инструментальных тестов на подключённом устройстве или эмуляторе:

```bash
./gradlew connectedAndroidTest
```

## 10. Известные настройки и ограничения

1. `RetrofitClient.kt` содержит локальный IP-адрес backend. Перед запуском в другой сети его нужно изменить.
2. В манифесте включён `usesCleartextTraffic="true"`, а текущий URL использует HTTP. Для production рекомендуется HTTPS и отключение незашифрованного трафика.
3. `QUERY_ALL_PACKAGES` используется для получения списка установленных приложений. При публикации в Google Play необходимо учитывать правила платформы и обосновать необходимость этого разрешения.
4. `google-services.json` и `local.properties` не включены в текстовую выгрузку исходников. Первый требуется настроить под собственный Firebase-проект; второй создаётся Android Studio локально.
5. В репозитории нет backend-папки и SQL DDL.
6. Подготовка `deletion_requests` сохраняет текст обращения и статус `prepared`; это не равнозначно фактической отправке запроса внешнему сервису.

## 11. Примеры API

Взаимодействие Android-приложения REVERSE с серверной частью осуществляется через REST API, реализованный с использованием FastAPI. Для защищённых запросов используется Firebase Authentication. Токен Firebase передаётся в заголовке `Authorization`.

### 11.1. Список API endpoints

| Метод | Endpoint | Назначение |
|---|---|---|
| GET | `/` | Проверка работы API |
| GET | `/health` | Проверка состояния сервера |
| GET | `/db-check` | Проверка подключения PostgreSQL |
| POST | `/auth/sync` | Синхронизация пользователя |
| POST | `/checks` | Сохранение результата проверки |
| GET | `/checks` | Получение истории проверок |
| DELETE | `/checks` | Очистка истории проверок |
| POST | `/deletion-requests` | Создание запроса на удаление данных |
| POST | `/profile/avatar` | Загрузка фотографии профиля |
| GET | `/profile/avatar` | Получение фотографии профиля |
| DELETE | `/profile/avatar` | Удаление фотографии профиля |

### 11.2. Сохранение результата проверки приложения

**Метод:** `POST`

**Endpoint:** `/checks`

**Назначение:** сохранение результата проверки приложения, включая оценку конфиденциальности и сведения о запрашиваемых разрешениях.

**Заголовки запроса:**

```http
POST /checks
Authorization: Bearer <FIREBASE_TOKEN>
Content-Type: application/json
```

**Тело запроса:**

```json
{
  "package_name": "com.example.android.apis",
  "app_name": "API Demos",
  "privacy_score": 100,
  "check_type": "privacy",
  "permissions": [
    {
      "permission_name": "android.permission.CAMERA",
      "is_granted": false,
      "risk_level": "high"
    },
    {
      "permission_name": "android.permission.INTERNET",
      "is_granted": true,
      "risk_level": "normal"
    }
  ]
}
```

**Пример успешного ответа:**

```json
{
  "status": "OK",
  "message": "Результат проверки сохранён",
  "check_id": 64
}
```

### 11.3. Получение истории проверок

**Метод:** `GET`

**Endpoint:** `/checks`

**Назначение:** получение истории проверок приложений текущего авторизованного пользователя. Результаты сортируются по дате проверки в порядке убывания.

**Заголовки запроса:**

```http
GET /checks
Authorization: Bearer <FIREBASE_TOKEN>
```

**Пример успешного ответа:**

```json
{
  "status": "OK",
  "checks": [
    {
      "id": 64,
      "app_name": "API Demos",
      "package_name": "com.example.android.apis",
      "privacy_score": 100,
      "check_type": "privacy",
      "permissions_count": 18
    }
  ]
}
```

### 11.4. Особенности взаимодействия с API

- Для авторизации используется Firebase Authentication.
- Защищённые endpoints требуют передачи Firebase ID Token в заголовке `Authorization`.
- Проверка токена выполняется серверной частью с использованием Firebase Admin SDK.
- Доступ к данным ограничивается идентификатором авторизованного пользователя (`uid`).
- Для взаимодействия с PostgreSQL используется SQLAlchemy.
- Передаваемые данные проверяются с помощью моделей Pydantic.
- Для передачи фотографий профиля используется формат multipart/form-data. Поддерживаются изображения JPG, PNG и WEBP размером не более 5 МБ.

**Примечание:** приведённые JSON-ответы являются примерами формата возвращаемых данных. Фактическое содержимое зависит от результатов выполнения запросов и данных, сохранённых в базе PostgreSQL.
