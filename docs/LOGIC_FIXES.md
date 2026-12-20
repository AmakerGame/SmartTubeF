# Ключові логічні виправлення

## 1. Не кешувати мережеву помилку як «не AI»

Тепер `ApiCoreManager.finishAiCheck()` кешує відповідь лише за умови успішного API-виклику та незмінного покоління налаштувань:

```java
if (success && generation == mSettingsGeneration && isAiCacheEnabled()) {
    mAiCache.put(videoId, new AiCacheEntry(isAi, SystemClock.elapsedRealtime()));
}
```

Тимчасова помилка більше не закріплює для відео хибний негативний результат. UI також не вимагає читати успішну відповідь назад із кешу: бейдж відображається і тоді, коли кеш вимкнено. Номер покоління перевіряється безпосередньо перед callback-ом, щоб запізніла відповідь не змінила картку після зміни налаштувань.

## 2. Обмежити фонові API-запити

```java
new ThreadPoolExecutor(
        2, 3, 30L, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(64),
        threadFactory,
        new ThreadPoolExecutor.AbortPolicy());
```

Це прибирає створення окремого потоку на кожну картку. Переповнення черги обробляється без зависання UI.

## 3. Розділити AI-бейдж картки та AI-опис у відомостях

`ApiData.isShowAiLabelEnabled()` стосується текстового disclosure у вікні відомостей. Він більше не вимикає перевірку AI-бейджів карток. Для карток використовується окремий UI-перемикач `MainUIData.isAiBadgeOnCardsEnabled()`.

## 4. Фільтрувати автоозвучку послідовно

У `TrackSelectorManager` доріжки `dubbed-auto` прибираються і з масиву для підбору мови, і з множини, яку повертає ручний audio picker. Фільтрація виконується до fast path для коротких списків, тому fallback не повертає приховані доріжки.

## 5. Не показувати результат для іншого відео

`VideoMenuPresenter` фіксує ID ще до початкового запиту метаданих, повторно перевіряє його після завантаження метаданих/формату та ще раз після запиту API. `PlayerUIController` теж звіряє поточний ID перед показом. Параметр показу AI-тексту читається повторно в момент callback-а, а приховування бейджа не блокує завантаження відсутнього опису.

## 6. Не запускати застарілу задачу після зміни налаштувань

Задача AI-перевірки може чекати в загальній черзі. На початку worker-а тепер перевіряється покоління налаштувань та увімкнений стан API; якщо користувач змінив налаштування, мережевий запит не починається. Перевірка також виконується при кешуванні та доставці результату.

## 7. Відновлювати звичайний бейдж після вимкнення AI

Якщо картка вже була прив'язана й отримала AI-бейдж, вимкнення опції карток або API не повинно залишати стару позначку на екрані. На наступному отриманні фокуса картка відновлює початковий badge text/color. Вікно інформації аналогічно читає поточний стан перемикача перед формуванням результату.

## Змінені основні файли

- `common/src/main/java/com/eds/smarttubef/common/misc/ApiCoreManager.java`
- `common/src/main/java/com/eds/smarttubef/common/prefs/ApiData.java`
- `common/src/main/java/com/eds/smarttubef/common/exoplayer/selector/TrackSelectorManager.java`
- `common/src/main/java/com/eds/smarttubef/common/app/presenters/dialogs/menu/VideoMenuPresenter.java`
- `common/src/main/java/com/eds/smarttubef/common/app/models/playback/controllers/PlayerUIController.java`
- `smarttubetv/src/main/java/com/eds/smarttubef/presenter/VideoCardPresenter.java`
- `.gitmodules`, `settings.gradle`, `prepare-dependencies.sh`, `prepare-dependencies.bat`

Повний patch доступний у `LOGIC_FIXES.patch`.


## 8. Вважати опис із самих пробілів відсутнім

Під час резервного завантаження опису перевіряється `trim().isEmpty()`, а не лише `null`/`length`. Тому пустий текст більше не блокує завантаження опису з іншого джерела/API.
