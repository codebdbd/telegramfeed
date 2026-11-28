# Архитектура Android-ридера Telegram-каналов

**Версия документа:** 1.0  
**Дата:** Ноябрь 2026 года  

Документ описывает техническую и системную архитектуру приложения в соответствии с техническим заданием.

---

## 1. Общие архитектурные принципы

Приложение построено по принципам **Clean Architecture** и **Offline-First Reactive Architecture**:

```
[ Compose UI ] 
      ↓ (StateFlow / Actions)
[ Feature ViewModels ] 
      ↓ (Use Cases / Repositories)
[ Domain & Core Modules ]
      ↓
[ Room DB / TDLib Client / Keystore / Media3 / ML Kit ]
```

- **Разделение ответственности:** UI никогда не взаимодействует с TDLib напрямую. Любое сетевое событие от TDLib сохраняется в локальную базу Room или трансформируется в доменные события.
- **Изоляция аккаунтов:** Каждый подключенный Telegram-аккаунт имеет собственный изолированный каталог на диске (`tdlibDataPath`), уникальный ключ шифрования БД TDLib в Android Keystore, а также фильтрацию записей в Room по составному ключу `accountId`.
- **Идемпотентность обновлений:** Все входящие сообщения, статусы и реакции обрабатываются методом `UPSERT` / `INSERT OR REPLACE` с предотвращением дубликатов.

---

## 2. Модель многопоточности TDLib

- Каждый аккаунт обслуживается отдельным экземпляром `TelegramClient`, управляемым через `TelegramClientManager`.
- Входящий поток TDLib callbacks перенаправляется в асинхронный `SharedFlow<TdApi.Update>` в пуле потоков `Dispatchers.IO`.
- Исходящие запросы оборачиваются в `suspendCancellableCoroutine`, связывая асинхронные callback-результаты с соответствующими coroutine continuations через `ConcurrentHashMap` счетчиков `requestId`.
- Исключения и ошибки Telegram API пробрасываются в виде типизированных `TelegramApiException`.

---

## 3. Алгоритм K-Way Merge и семантика курсоров

### 3.1. K-Way Merge
При формировании единой хронологической ленты из сотен активных каналов с разной частотой публикаций применяется алгоритм k-way слияния на основе приоритетной очереди (`PriorityQueue`):

```kotlin
val comparator = Comparator<MergeItem<T>> { a, b ->
    val dateComp = b.publishedAt.compareTo(a.publishedAt) // Descending
    if (dateComp != 0) return@Comparator dateComp

    val chatComp = b.chatId.compareTo(a.chatId) // Stable tie-breaker 1
    if (chatComp != 0) return@Comparator chatComp

    b.messageId.compareTo(a.messageId) // Stable tie-breaker 2
}
```

- **Стабильный ключ сортировки:** `(publishedAt DESC, chatId DESC, messageId DESC)`.
- **Целевая страница:** 50 публикаций.
- **High-Watermark:** Исключает пропуск промежуточных постов более медленных каналов при дозагрузке истории.

### 3.2. Курсоры синхронизации (`SyncCursor`)
Для каждого источника хранится пара указателей:
- `newestSeenId`: наивысший полученный идентификатор сообщения (для подгрузки свежих постов вверх).
- `oldestLoadedId`: наименьший загруженный идентификатор сообщения (для пагинации истории вниз).
- `lastReconciledAt`: временная метка последней успешной сверки.

---

## 4. Схема базы данных Room (ERD)

База данных SQLite под управлением Room содержит 20 таблиц:

```
+-------------------+       +--------------------+       +--------------------+
|     accounts      |       |      sources       |       |     categories     |
+-------------------+       +--------------------+       +--------------------+
| localAccountId PK |<------| accountId, chatId  |<------| accountId, catId   |
| telegramUserId    |       | title, enabled     |       | title, order       |
| authState         |       | isNew, accessState |       +--------------------+
+-------------------+       +--------------------+                 |
         |                            |                            |
         |                            +-------------+--------------+
         |                                          |
         v                                          v
+-------------------+                     +--------------------+
|     messages      |                     |  category_sources  |
+-------------------+                     +--------------------+
| accountId, chatId |                     | accountId, catId,  |
| messageId (PK)    |                     | chatId (PK)        |
| publishedAt (IDX) |                     +--------------------+
| formattedText     |
| mediaRefs         |
| pinned, deletedAt |
+-------------------+
         |
         +-------------------+--------------------+
         |                   |                    |
         v                   v                    v
+------------------+ +-----------------+ +-------------------+
|  read_progress   | |    bookmarks    | | duplicate_clusters|
+------------------+ +-----------------+ +-------------------+
| accountId,chatId | | bookmarkId (PK) | | clusterId (PK)    |
| messageId (PK)   | | accountId       | | exactFingerprint  |
| localRead        | | savedSnapshot   | +-------------------+
| viewedAt         | | deletedInTG     |           |
+------------------+ +-----------------+           v
                                         +-------------------+
                                         |  cluster_members  |
                                         +-------------------+
                                         | clusterId,accId,  |
                                         | chatId,msgId (PK) |
                                         +-------------------+
```

- **FTS4:** Виртуальная таблица `messages_fts` привязана через триггеры SQLite к `messages` для мгновенного полнотекстового поиска без задержек.

---

## 5. Механизм отслеживания прочитанного

- **Короткие сообщения:** Помечаются как локально прочитанные после нахождения в области видимости (`viewport`) $\ge 2$ секунд.
- **Длинные сообщения:** Помечаются после прокрутки до нижнего края карточки.
- **Скрытие карточек:** Прочитанные карточки не исчезают резко на глазах у пользователя, а скрываются только при переходе/следующей прокрутке списка.
- **Правило 90 дней:** Фоновая автоочистка удаляет только прочитанные сообщения старше 90 дней (по умолчанию), не затрагивая непрочитанные сообщения и сохраненные закладки.
- При повторной синхронизации ранее очищенные прочитанные сообщения не подгружаются повторно благодаря сохранению водяных знаков (`watermark`) в таблице `sync_cursors`.
