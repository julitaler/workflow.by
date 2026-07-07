# Шлюз интеграции с workflow.by

[![Java](https://img.shields.io/badge/Java-21-blue.svg)](https://openjdk.java.net/)
[![Gradle](https://img.shields.io/badge/Gradle-8.x-brightgreen.svg)](https://gradle.org/)
[![License](https://img.shields.io/badge/License-Private-red.svg)]()

Шлюз автоматизирует обработку биллинговых документов оператора МТС и их отправку в систему документооборота **workflow.by**. Приложение реализует конвейерную обработку: получение файлов с почты → подписание ЭЦП → обогащение данными из биллинга → отправка по API.

---

## 📋 Содержание

- [О проекте](#о-проекте)
- [Архитектура](#архитектура)
- [Требования](#требования)
- [Быстрый старт](#быстрый-старт)
- [Конфигурация](#конфигурация)
- [Режимы работы](#режимы-работы)
- [Конвейер обработки](#конвейер-обработки)
- [API и дашборд](#api-и-дашборд)
- [Структура проекта](#структура-проекта)
- [База данных](#база-данных)
- [Тестирование](#тестирование)
- [Развёртывание в production](#развёртывание-в-production)
- [Troubleshooting](#troubleshooting)

---

## 📖 О проекте

Шлюз предназначен для автоматизации процесса обработки счетов-актов от оператора МТС. Основные возможности:

- **Автоматический приём файлов** через IMAP или из локального каталога (demo-режим)
- **Парсинг имён файлов** вида `MTS_<лицевой счёт>_<период ГГГММ>_<идентификатор>.pdf`
- **Подписание документов ЭЦП** через внешнюю утилиту или demo-имитация
- **Извлечение данных из PDF** без внешних зависимостей (встроенный парсер)
- **Парсинг счетов-актов** с извлечением строк НДС/ОКЭД
- **Обогащение данными биллинга** (демо- или реальный источник)
- **Формирование JSON-обёртки** согласно спецификации workflow.by
- **Отправка по HTTP API** с авторизацией Bearer Token
- **Встроенный веб-дашборд** для мониторинга статусов
- **Встроенная БД H2** для хранения истории обработки

---

## 🏗 Архитектура

```
┌─────────────────┐     ┌──────────────────┐     ┌─────────────────┐
│  Почтовый ящик  │────▶│  MailSource     │────▶│  FetchedFile    │
│  (IMAP / Demo)  │     │  (Шаг 1)        │     │  (локальный путь)│
└─────────────────┘     └──────────────────┘     └─────────────────┘
                                                        │
                                                        ▼
┌─────────────────┐     ┌──────────────────┐     ┌─────────────────┐
│  workflow.by    │◀────│  ApiSendStep    │◀────│  EnrichStep     │
│  API            │     │  (Шаг 3.2)      │     │  (Шаг 3.1)      │
└─────────────────┘     └──────────────────┘     └─────────────────┘
                                                        ▲
                                                        │
┌─────────────────┐     ┌──────────────────┐     ┌─────────────────┐
│  Утилита ЭЦП    │◀────│  SignStep       │◀────│  DocumentPackage│
│  (внешняя)      │     │  (Шаг 2)        │     │  (БД H2)        │
└─────────────────┘     └──────────────────┘     └─────────────────┘
```

### Компоненты

| Компонент | Описание |
|-----------|----------|
| **MailSource** | Источник входящих файлов (IMAP или демо-каталог) |
| **SignStep** | Шаг подписания документа ЭЦП |
| **EnrichStep** | Извлечение текста, парсинг счёта-акта, обогащение биллингом |
| **ApiSendStep** | Отправка JSON-пакета на workflow.by |
| **Pipeline** | Оркестратор шагов конвейера |
| **DashboardServer** | Веб-интерфейс мониторинга (порт 8080) |
| **Database (H2)** | Хранение статусов и истории обработки |

---

## ⚙ Требования

| Требование | Версия | Примечание |
|------------|--------|------------|
| **JDK** | 21+ | Обязательно (используются text blocks, records) |
| **Gradle** | 8.x | Рекомендуется Gradle Wrapper |
| **H2 Database** | 2.2.224 | Встроенная, не требует установки |
| **Jakarta Mail** | 2.1.3 | Только для production (IMAP) |

### Опционально (для production)

- **IMAP-сервер** (например, Gmail, Exchange, корпоративная почта)
- **Утилита ЭЦП** (криптографическое ПО для подписания)
- **Доступ к API workflow.by** (URL + токен авторизации)

---

## 🚀 Быстрый старт

### 1. Клонирование репозитория

```bash
git clone <repository-url>
cd <project-directory>
```

### 2. Запуск в demo-режиме

Demo-режим работает «из коробки» — не требуется настройка IMAP, ЭЦП и API:

```bash
# Linux / macOS
./gradlew run

# Windows
gradlew.bat run
```

### 3. Проверка работы

1. Создайте директорию `demo-inbox/` в корне проекта
2. Положите туда файл с именем вида:
   ```
   MTS_207321470798_202603_9280503800.pdf
   ```
3. Через 5 секунд файл будет обработан
4. Откройте браузер: **http://localhost:8080/**

### 4. Остановка приложения

```bash
Ctrl+C в терминале
```

---

## 🔧 Конфигурация

Все настройки хранятся в файле [`src/main/resources/application.properties`](src/main/resources/application.properties).

### Файл конфигурации

```properties
# === Режим работы ===
# true  — demo: без реального почтового сервера/ЭЦП/API
# false — реальная интеграция
demo.mode=true

# === База данных (встроенная H2) ===
db.url=jdbc:h2:./data/gateway;AUTO_SERVER=TRUE
db.user=sa
db.password=

# === Каталоги ===
demo.inbox.dir=demo-inbox
download.dir=data/downloads

# === IMAP (используется при demo.mode=false) ===
imap.host=
imap.port=993
imap.user=
imap.password=
imap.folder=INBOX

# === ЭЦП (используется при demo.mode=false) ===
# Шаблон команды утилиты подписания; {in} и {out} — пути файлов
sign.command=

# === API workflow.by ===
api.url=http://workflow.by/api/documents
api.token=

# === Дашборд ===
dashboard.port=8080

# === Планировщик ===
poll.interval.seconds=5
```

### Переопределение настроек

Настройки можно переопределить через системные свойства JVM:

```bash
java -Ddemo.mode=false \
     -Dimap.host=imap.example.com \
     -Dimap.user=user@example.com \
     -Dimap.password=secret \
     -Dapi.token=your-token-here \
     -jar build/libs/gateway.jar
```

---

## 🎭 Режимы работы

### Demo-режим (`demo.mode=true`)

| Компонент | Поведение |
|-----------|-----------|
| **MailSource** | Читает файлы из `demo-inbox/`, копирует в `data/downloads/`, удаляет оригинал |
| **SignStep** | Создаёт файл `.sig` с текстом "DEMO-ЭЦП для <имя файла>" |
| **DocumentTextExtractor** | Возвращает образец из `samples/sample-invoice.txt` |
| **BillingSource** | Генерирует фиктивные данные биллинга |
| **ApiSendStep** | Имитирует успешную отправку (200 OK) |

**Преимущества:**
- Не требует внешних сервисов
- Идеально для разработки и демонстрации
- Все данные локальны

### Production-режим (`demo.mode=false`)

| Компонент | Требуется настроить |
|-----------|---------------------|
| **ImapMailSource** | IMAP-сервер, учётные данные |
| **SignStep** | Утилита ЭЦП (команда в `sign.command`) |
| **PlainPdfTextExtractor** | Реальные PDF-файлы |
| **BillingSource** | Интеграция с биллинговой системой |
| **ApiSendStep** | URL и токен workflow.by API |

---

## 🔄 Конвейер обработки

### Этапы конвейера

```
FETCHED → SIGNED → ENRICHED → SENT
   │          │          │
   │          │          └─ SEND_ERROR
   │          └─ ENRICH_ERROR
   └─ SIGN_ERROR
```

### Детальное описание шагов

#### Шаг 1: Получение файла (MailSource)

**Вход:** Почтовый ящик (IMAP) или каталог `demo-inbox/`  
**Выход:** `FetchedFile` с локальным путём к файлу

**Процесс:**
1. Поиск новых PDF-файлов
2. Скачивание/копирование в `data/downloads/`
3. Пометка письма на удаление (IMAP: `Flags.Flag.DELETED`)
4. Фиксация в БД со статусом `FETCHED`

#### Шаг 2: Подписание ЭЦП (SignStep)

**Вход:** Исходный PDF-файл  
**Выход:** Файл подписи `.sig`

**Команда ЭЦП (шаблон):**
```properties
sign.command=/usr/bin/sign-tool sign --input={in} --output={out}
```

**Плейсхолдеры:**
- `{in}` — путь к исходному файлу
- `{out}` — путь к файлу подписи

#### Шаг 3.1: Обогащение (EnrichStep)

**Вход:** PDF-файл + метаданные пакета  
**Выход:** JSON-обёртка в поле `payload`

**Процесс:**
1. Извлечение текста из PDF (`DocumentTextExtractor`)
2. Парсинг счёта-акта (`InvoiceParser`):
   - Номер и дата счёта
   - Период оказания услуг
   - Реквизиты клиента (название, УНП, лицевой счёт)
   - Договор (номер и дата)
   - Строки начислений по ставкам НДС и ОКЭД
   - Итоговые суммы (без НДС, НДС, с НДС)
3. Запрос данных биллинга (`BillingSource.lookup()`)
4. Сборка JSON-обёртки (`DocumentWrapperBuilder`)

**Пример извлечённых данных:**
```json
{
  "invoice": {
    "number": "9280503800",
    "date": "31.03.2026",
    "periodFrom": "01.03.2026",
    "periodTo": "31.03.2026",
    "clientName": "ООО \"Земля и люди\"",
    "clientUnp": "100000000",
    "account": "207321470798",
    "contractNumber": "107321797853",
    "contractDate": "28.02.2023",
    "totalNoVat": 85.76,
    "totalVat": 19.78,
    "totalWithVat": 105.54,
    "lines": [
      {
        "vatRate": 20,
        "oked": "63119",
        "amountNoVat": 33.33,
        "vatAmount": 6.67,
        "totalAmount": 40.00
      },
      {
        "vatRate": 25,
        "oked": "61200_25",
        "amountNoVat": 52.43,
        "vatAmount": 13.11,
        "totalAmount": 65.54
      }
    ]
  }
}
```

#### Шаг 3.2: Отправка по API (ApiSendStep)

**Вход:** JSON-обёртка из `payload`  
**Выход:** Ответ сервера в поле `apiResponse`

**Запрос:**
```http
POST http://workflow.by/api/documents
Content-Type: application/json
Authorization: Bearer <token>

{
  "document": { ... },
  "invoice": { ... },
  "billing": { ... }
}
```

**Обработка ответа:**
- Код 2xx → статус `SENT`
- Код 4xx/5xx → статус `SEND_ERROR`, запись ошибки

---

## 🌐 API и дашборд

### Веб-дашборд

**URL:** http://localhost:8080/

**Возможности:**
- Таблица всех обработанных пакетов
- Визуализация прогресса конвейера (4 точки)
- Цветовая индикация статусов (зелёный = успех, красный = ошибка)
- Просмотр JSON-обёртки документа (сворачиваемый блок)
- Автообновление каждые 5 секунд

**Столбцы таблицы:**
| Столбец | Описание |
|---------|----------|
| **#** | ID записи в БД |
| **Файл** | Имя файла документа |
| **Лицевой счёт** | Счёт из имени файла |
| **Период** | Период (ГГММ) из имени файла |
| **Статус** | Текущий статус пакета |
| **Прогресс** | Визуализация пройденных этапов |
| **Пакет (JSON)** | Сформированная JSON-обёртка |
| **Обновлён** | Время последнего обновления |

### REST API

#### GET /api/packages

Возвращает список всех пакетов в формате JSON.

**Пример ответа:**
```json
[
  {
    "id": 1,
    "fileName": "MTS_207321470798_202603_9280503800.pdf",
    "account": "207321470798",
    "period": "202603",
    "status": "SENT",
    "sourcePath": "data/downloads/MTS_207321470798_202603_9280503800.pdf",
    "signedPath": "data/downloads/MTS_207321470798_202603_9280503800.pdf.sig",
    "payload": "{...}",
    "apiResponse": "DEMO: 200 OK, пакет принят workflow.by",
    "error": null,
    "fetchedAt": "2026-07-07T18:00:00Z",
    "updatedAt": "2026-07-07T18:00:05Z"
  }
]
```

#### GET /static/style.css

CSS-стили дашборда (тёмная тема).

---

## 📁 Структура проекта

```
workspace/
├── src/
│   ├── main/
│   │   ├── java/org/example/gateway/
│   │   │   ├── GatewayApp.java              # Точка входа
│   │   │   ├── config/
│   │   │   │   └── AppConfig.java           # Конфигурация
│   │   │   ├── db/
│   │   │   │   ├── Database.java            # Подключение к H2
│   │   │   │   └── StatusRepository.java    # CRUD операций с БД
│   │   │   ├── model/
│   │   │   │   ├── DocumentPackage.java     # Сущность пакета
│   │   │   │   ├── PackageStatus.java       # Статусы конвейера
│   │   │   │   ├── FileNameParser.java      # Парсинг имён файлов
│   │   │   │   ├── ExtractedInvoice.java    # Данные счёта-акта
│   │   │   │   ├── InvoiceLine.java         # Строка начисления
│   │   │   │   ├── InvoiceParser.java       # Парсинг текста счёта
│   │   │   │   └── DocumentWrapperBuilder.java # Сборка JSON
│   │   │   ├── pipeline/
│   │   │   │   ├── Pipeline.java            # Оркестратор
│   │   │   │   └── PipelineStep.java        # Интерфейс шага
│   │   │   ├── steps/
│   │   │   │   ├── MailSource.java          # Интерфейс источника
│   │   │   │   ├── ImapMailSource.java      # IMAP-реализация
│   │   │   │   ├── DemoMailSource.java      # Демо-реализация
│   │   │   │   ├── SignStep.java            # Подписание ЭЦП
│   │   │   │   ├── DocumentTextExtractor.java # Интерфейс извлечения
│   │   │   │   ├── PlainPdfTextExtractor.java # PDF → текст
│   │   │   │   ├── DemoDocumentTextExtractor.java # Демо-текст
│   │   │   │   ├── BillingSource.java       # Интерфейс биллинга
│   │   │   │   ├── DemoBillingSource.java   # Демо-биллинг
│   │   │   │   ├── EnrichStep.java          # Обогащение
│   │   │   │   └── ApiSendStep.java         # Отправка по API
│   │   │   └── web/
│   │   │       └── DashboardServer.java     # Веб-сервер
│   │   └── resources/
│   │       ├── application.properties       # Конфигурация
│   │       ├── samples/
│   │       │   └── sample-invoice.txt       # Образец счёта-акта
│   │       └── web/
│   │           └── style.css                # Стили дашборда
│   └── test/
│       └── java/org/example/gateway/
│           └── model/
│               ├── FileNameParserTest.java  # Тесты парсера имён
│               └── InvoiceParserTest.java   # Тесты парсера счёта
├── data/                                    # БД и загрузки
├── demo-inbox/                              # Demo-входящие
├── build.gradle.kts                         # Сборка Gradle
├── settings.gradle.kts                      # Настройки Gradle
└── gradlew / gradlew.bat                    # Gradle Wrapper
```

---

## 💾 База данных

### Схема БД (H2)

```sql
CREATE TABLE packages (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    file_name    VARCHAR(512) NOT NULL,
    account      VARCHAR(128),
    period       VARCHAR(16),
    status       VARCHAR(32)  NOT NULL,
    source_path  VARCHAR(1024),
    signed_path  VARCHAR(1024),
    payload      CLOB,
    api_response CLOB,
    error        CLOB,
    fetched_at   TIMESTAMP    NOT NULL,
    updated_at   TIMESTAMP    NOT NULL
);
```

### Расположение БД

- **Путь:** `data/gateway.mv.db` (и `.trace.db`)
- **Режим:** `AUTO_SERVER=TRUE` (конкурентный доступ планировщика и дашборда)
- **Подключение:** JDBC URL `jdbc:h2:./data/gateway`

### Просмотр данных

Для прямого доступа к БД используйте H2 Console:

```bash
java -cp gradle/caches/modules-2/files-2.1/com.h2database/h2/*/h2-*.jar org.h2.tools.Console
```

Или подключитесь через IntelliJ IDEA / DBeaver:
- **JDBC URL:** `jdbc:h2:./data/gateway`
- **User:** `sa`
- **Password:** (пустой)

---

## 🧪 Тестирование

### Запуск тестов

```bash
./gradlew test
```

### Покрытие тестами

| Класс | Тесты | Описание |
|-------|-------|----------|
| **FileNameParserTest** | `parsesMtsFileName()` | Парсинг корректного имени |
| | `handlesNonMatchingNameGracefully()` | Обработка некорректного имени |
| **InvoiceParserTest** | `extractsTwoLinesWithDifferentVatAndOked()` | Извлечение строк НДС/ОКЭД |
| | `extractsHeaderFields()` | Парсинг шапки счёта |
| | `handlesEmptyTextGracefully()` | Устойчивость к пустому тексту |

### Образец теста

```java
@Test
void parsesMtsFileName() {
    DocumentPackage pkg = FileNameParser.parse("MTS_207321470798_202603_9280503800.pdf");
    assertEquals("207321470798", pkg.getAccount());
    assertEquals("202603", pkg.getPeriod());
    assertEquals(PackageStatus.FETCHED, pkg.getStatus());
}
```

---

## 🚢 Развёртывание в production

### 1. Подготовка окружения

```bash
# Установка JDK 21
sudo apt install openjdk-21-jdk  # Ubuntu/Debian

# Проверка версии
java -version  # должно быть 21+
```

### 2. Настройка конфигурации

Создайте `application.properties` с production-настройками:

```properties
demo.mode=false

# IMAP
imap.host=imap.company.com
imap.port=993
imap.user=billing@company.com
imap.password=SecurePassword123
imap.folder=INBOX

# ЭЦП
sign.command=/opt/crypto/sign --key=/etc/keys/private.key --input={in} --output={out}

# API
api.url=https://workflow.by/api/documents
api.token=eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

# БД (опционально внешний PostgreSQL)
# db.url=jdbc:postgresql://localhost:5432/gateway
# db.user=gateway
# db.password=DbPassword123
```

### 3. Сборка JAR

```bash
./gradlew clean build
```

JAR-файл будет создан в `build/libs/`.

### 4. Запуск сервиса

```bash
java -jar build/libs/gateway-1.0-SNAPSHOT.jar &
```

Или создайте systemd-сервис:

```ini
# /etc/systemd/system/gateway.service
[Unit]
Description=Workflow.by Integration Gateway
After=network.target

[Service]
Type=simple
User=gateway
WorkingDirectory=/opt/gateway
ExecStart=/usr/bin/java -jar build/libs/gateway-1.0-SNAPSHOT.jar
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl enable gateway
sudo systemctl start gateway
sudo systemctl status gateway
```

### 5. Настройка reverse proxy (опционально)

Для доступа к дашборду через Nginx:

```nginx
server {
    listen 80;
    server_name gateway.company.com;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

---

## 🔧 Troubleshooting

### Проблема: Файлы не обрабатываются

**Проверка:**
1. Убедитесь, что файлы лежат в `demo-inbox/` (или приходят на IMAP)
2. Проверьте логи приложения
3. Убедитесь, что имя файла соответствует шаблону `MTS_*.pdf`

**Решение:**
```bash
ls -la demo-inbox/
tail -f logs/gateway.log
```

### Проблема: Ошибка подключения к IMAP

**Симптомы:**
```
jakarta.mail.MessagingException: Could not connect to host
```

**Проверка:**
1. Проверьте настройки IMAP в `application.properties`
2. Убедитесь, что порт открыт:
   ```bash
   telnet imap.example.com 993
   ```
3. Проверьте логин/пароль

**Решение:**
- Для Gmail включите «Ненадёжные приложения» или используйте App Password
- Для корпоративной почты обратитесь к администратору

### Проблема: Ошибка подписания ЭЦП

**Симптомы:**
```
Утилита ЭЦП вернула код 1
```

**Проверка:**
1. Проверьте путь к утилите в `sign.command`
2. Убедитесь, что утилита доступна из PATH
3. Проверьте права доступа к ключам ЭЦП

**Решение:**
```bash
# Тест команды вручную
/usr/bin/sign-tool sign --input=test.pdf --output=test.pdf.sig
echo $?  # должно быть 0
```

### Проблема: Ошибка API workflow.by

**Симптомы:**
```
API workflow.by вернул код 401
```

**Проверка:**
1. Проверьте токен в `api.token`
2. Убедитесь, что токен не истёк
3. Проверьте URL API

**Решение:**
- Обновите токен авторизации
- Сверьтесь с документацией workflow.by API

### Проблема: Дашборд недоступен

**Симптомы:**
```
Connection refused на порту 8080
```

**Проверка:**
1. Убедитесь, что приложение запущено
2. Проверьте, не занят ли порт:
   ```bash
   netstat -tlnp | grep 8080
   ```

**Решение:**
- Измените порт в `dashboard.port`
- Освободите порт 8080

---

## 📊 Мониторинг и логи

### Логирование

Приложение использует `java.util.logging`. Логи выводятся в консоль.

**Уровни логирования:**
- `INFO` — запуск, завершение шагов, новые файлы
- `WARNING` — ошибки шагов конвейера
- `SEVERE` — критические ошибки

### Метрики для мониторинга

| Метрика | Где смотреть |
|---------|--------------|
| Количество обработанных файлов | Дашборд (счётчик строк) |
| Статусы пакетов | Дашборд (цветовые бейджи) |
| Ошибки | Дашборд (красные бейджи) + логи |
| Время обработки | Разница `updated_at - fetched_at` в БД |

---

## 📝 Лицензия

Проект является внутренней разработкой и не распространяется под открытой лицензией.

---

## 👥 Контакты

По вопросам интеграции обращайтесь к команде разработки.

---

## 📚 Дополнительные материалы

- [Документация Jakarta Mail](https://jakarta.ee/specifications/mail/2.1/)
- [Документация H2 Database](https://h2database.com/html/documentation.html)
- [Gson User Guide](https://github.com/google/gson/blob/main/UserGuide.md)
- [Java HttpClient Documentation](https://docs.oracle.com/en/java/javase/21/docs/api/java.net.http/java/net/http/HttpClient.html)
