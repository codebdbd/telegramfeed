# Android-ридер Telegram-каналов (Telegram Feed Reader)

**Версия:** 0.1.0  
**Платформа:** Android 8.0+ (minSdk 26, targetSdk 34)  
**Язык:** Kotlin 1.9.22, Jetpack Compose, Material 3, TDLib

Автономный специализированный Android-клиент Telegram, ориентированный на чтение каналов в единой хронологической ленте без серверной прослойки, со строгим разделением групп и каналов, локальной базой данных Room и зашифрованным резервным копированием.

---

## 1. Системные требования и среда сборки

- **JDK:** OpenJDK 17 (Java 17 LTS)
- **Android SDK:** Compile SDK 34, Build Tools 34.0.0, Platform Tools
- **Gradle:** 8.6 (через включенный `gradlew` wrapper)
- **Архитектура устройств:** arm64-v8a (первично), armeabi-v7a, x86_64 (эмуляторы)
- **Операционные системы сборщика:** Linux, macOS, Windows

---

## 2. Подготовка API ID и API Hash

Для подключения к Telegram API требуются параметры разработчика:
1. Авторизуйтесь на портале [my.telegram.org](https://my.telegram.org).
2. Перейдите в раздел **API development tools**.
3. Создайте новое приложение и получите `api_id` и `api_hash`.
4. Добавьте их в ваш локальный `local.properties`:
   ```properties
   telegram.api.id=12345678
   telegram.api.hash=0123456789abcdef0123456789abcdef
   ```
   *Примечание:* Параметры внедряются в `BuildConfig` при компиляции и никогда не коммитятся в систему контроля версий.

---

## 3. Сборка проекта

### Сборка отладочного APK (Debug):
```bash
./gradlew assembleDebug
```
Готовый артефакт: `app/build/outputs/apk/debug/app-debug.apk`

### Запуск модульных тестов:
```bash
./gradlew test
```

### Сборка релизного APK (Release):
Для сборки релизного APK с подписью настройте параметры Keystore в `app/build.gradle.kts` или передайте через переменные окружения:
```bash
./gradlew assembleRelease
```
Готовый артефакт: `app/build/outputs/apk/release/app-release.apk`

---

## 4. Структура модулей проекта

```
telegram_feed/
├── app/                  # Application, Activity, Top-level Navigation, Theme
├── core/
│   ├── model/            # Чистые domain-сущности и состояния
│   ├── database/         # Room SQLite (20 entities, 17 DAOs, FTS4)
│   ├── telegram/         # TDLib клиент, авторизация, поток updates
│   ├── security/         # Android Keystore, AES-256-GCM, биометрия
│   ├── sync/             # K-way merge, sync-курсоры, backoff
│   ├── media/            # Media3 ExoPlayer, кэш-менеджер, LRU
│   ├── translation/      # Google ML Kit On-Device Translation
│   ├── export/           # Зашифрованный бэкап (PBKDF2), экспорт в HTML/MD/PDF
│   └── designsystem/     # Material 3 тема, типографика, общие компоненты
└── feature/
    ├── auth/             # Экран дисклеймера, ввод телефона, OTP, 2FA
    ├── feed/             # Главная лента, скрытие прочитанного, категории
    ├── sources/          # Обнаружение (все OFF), массовые действия, инфо канала
    ├── groups/           # Отдельная вкладка групп, история переписки, отправка
    ├── comments/         # Тред комментариев, старые сверху, ответы, реакции
    ├── search/           # Глобальный FTS + Telegram API поиск
    ├── bookmarks/        # Папки закладок, сохранение удаленных из TG
    ├── statistics/       # Локальная статистика чтения (день/неделя/месяц)
    ├── settings/         # Управление аккаунтами, автоочистка, темы, бэкап
    └── diagnostics/      # Обезличенный журнал системы, экспорт отчета
```

---

## 5. Соответствие Telegram API Terms

- Приложение четко обозначает себя как сторонний клиент.
- Все вновь обнаруженные каналы по умолчанию находятся в выключенном состоянии (**OFF**).
- Отсутствует скрытый режим («ghost mode»), который нарушал бы штатную передачу статусов прочитанного на серверах Telegram.
- Не осуществляется модификация или запрещенное скрытие sponsored messages.
- Поддерживается защита защищенного контента (Protected Content) при экспорте и пересылке.
- Данные пользователей не передаются на сторонние серверы и не используются для обучения моделей ИИ.
