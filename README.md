# AI-ассистент преподавателя

Учебный проект по дисциплине «Объектно-ориентированное программирование» (ОГУ).

Настольная программа (окно JavaFX) помогает преподавателю готовиться к занятиям: составляет черновик
плана занятия, предлагает вопросы для семинара и проверяет работы студентов трёх типов — тесты, эссе
и задачи. Решение о содержании занятия и итоговая оценка всегда остаются за преподавателем.

**Сейчас готов этап 1 — рабочий прототип.** Работают все четыре вкладки главного окна, данные
сохраняются в базе SQLite, нейросеть подключается через общий интерфейс `LlmClient`: заглушка
(по умолчанию) или Claude от компании Anthropic.

## Технологии

| Что | Чем |
|---|---|
| Язык | Java 17 |
| Окна | JavaFX 21: разметка в FXML (можно открыть в Scene Builder), оформление в CSS |
| Каркас | Spring Boot 3.5: сервисы, внедрение зависимостей, небольшой REST-сервис |
| Нейросеть | Claude (Anthropic) через официальную библиотеку `anthropic-java`; заглушка `MockLlmClient` |
| База данных | SQLite, чистый JDBC (`Connection`, `PreparedStatement`, `ResultSet`) |
| JSON | Gson |
| Сборка | Maven (есть `mvnw.cmd`, ставить Maven отдельно не нужно); exe-файл — `jpackage` из JDK |

## Как запустить

### В IntelliJ IDEA

1. **File → Open** и выбрать папку проекта (ту, где лежит `pom.xml`). IDEA сама скачает библиотеки,
   в том числе JavaFX и библиотеку Anthropic.
2. Нужен JDK 17 или новее: **File → Project Structure → SDK**. Уже скачанный JDK 21 лежит в
   `C:\Users\<имя>\.jdks\jdk-21.0.13.1+2` (**Add SDK → JDK** и выбрать эту папку),
   либо **Download JDK**, версия 17 или новее.
3. Открыть `src/main/java/ru/osu/assistant/App.java` и нажать зелёный треугольник рядом с `main`.
4. Откроется окно программы с четырьмя вкладками.

В консоли при запуске может появиться строка
`WARNING: Unsupported JavaFX configuration: classes were loaded from 'unnamed module'`.
Это не ошибка: так JavaFX сообщает, что подключена как обычная библиотека, а не как модуль.
На работу программы это не влияет.

### Из командной строки

Нужна переменная `JAVA_HOME`, указывающая на JDK 17 или новее:

```
mvnw.cmd spring-boot:run
```

Или собрать один jar-файл и запустить его:

```
mvnw.cmd package
java -jar target\teacher-assistant-0.1.0.jar
```

### Одним exe-файлом

Готовая программа уже собрана: папка `dist\TeacherAssistant` (около 175 МБ), запуск — двойной
щелчок по `TeacherAssistant.exe`. Java лежит внутри этой папки, поэтому на компьютере преподавателя
ничего устанавливать не нужно. Папку можно целиком скопировать на другой компьютер с Windows.

Пересобирать её нужно только после изменения кода: двойной щелчок по `build-exe.cmd` в папке проекта.
Сценарию нужен JDK 17 или новее с программой `jpackage`. JDK, скачанный через IntelliJ IDEA
(папка `C:\Users\<имя>\.jdks`), он находит сам — у нас там уже лежит Eclipse Temurin 21. Если JDK
лежит в другом месте, укажите путь к нему в переменной `JAVA_HOME` перед запуском сценария.
База `assistant.db` и файл `config.properties` рядом с exe при пересборке сохраняются.

Файл `config.properties` с ключом Claude кладётся рядом с `TeacherAssistant.exe`, там же программа
создаёт базу `assistant.db`. Держите папку там, где разрешена запись (Рабочий стол, Документы),
а не в Program Files. Один exe-файл без папки собрать нельзя: программе нужна своя Java,
а для установщика (одного файла setup.exe) понадобился бы ещё набор WiX Toolset.

По умолчанию работает заглушка `MockLlmClient`: программа запускается без интернета и без ключей,
ответы заготовлены заранее, но в них подставляются тема и параметры занятия. Заглушка отвечает
примерно за секунду, поэтому видно, что окно во время запроса не зависает.

## Подключение Claude

1. Зарегистрироваться на https://console.anthropic.com, пополнить баланс в разделе **Billing** и создать
   ключ в разделе **API Keys** (кнопка **Create Key**). Ключ показывается один раз — сразу скопируйте его.
2. Скопировать `config.properties.example` в `config.properties` (рядом с `pom.xml`) и вписать ключ:
   ```
   llm.provider=claude
   anthropic.apiKey=ваш_ключ
   ```
   Вместо файла ключ можно задать переменной окружения `ANTHROPIC_API_KEY`.
3. Перезапустить программу — в заголовке окна появится «Claude (claude-opus-5-5)».

Никаких дополнительных сертификатов устанавливать не нужно: соединение защищено обычным HTTPS.
Запросы к Claude платные — Anthropic списывает деньги за каждый токен запроса и ответа (цены на сайте
Anthropic). Настройка `anthropic.effort` (low, medium, high) управляет тщательностью ответа: выше —
точнее, но дольше и дороже. Модель задаётся настройкой `anthropic.model` (по умолчанию `claude-opus-5-5`).

Ключ нельзя никому передавать и нельзя выкладывать в репозиторий: файл `config.properties` уже есть
в `.gitignore`. Если ключ всё же попал в чужие руки, удалите его в консоли Anthropic и создайте новый.

Если Claude откажется отвечать на запрос (сработает защита Anthropic), сервер сам попробует
подходящую запасную модель — это включено в программе параметром `fallbacks`.

## Что умеет этап 1

| Вкладка | Что работает |
|---|---|
| План занятия | генерация плана по дисциплине, теме, типу, длительности и курсу в фоновом потоке (окно не зависает); время генерации; оценка звёздами 1–5; последние планы; переход к вопросам занятия |
| Вопросы к семинару | генерация N вопросов к сохранённому занятию, кнопка «Ещё вопросы», оценка каждого вопроса звёздами 1–5, средняя оценка |
| Проверка работ | тест — по ключу без нейросети; эссе — нейросеть по критериям; задача — сверка ответа + комментарий нейросети; готовые примеры в один клик |
| История и статистика | показатели по трём критериям полезности; все планы с фильтром по дисциплине; двойной щелчок открывает план |

Пока открыто окно, внутри программы работает REST-сервис Spring Boot (только для этого компьютера):
`GET http://localhost:8080/api/stats`, `GET /api/plans`, `GET /api/plans/{id}` — те же данные в формате JSON
для других программ. Если порт 8080 занят, его можно поменять в `config.properties`: `server.port=8081`.

## Структура проекта

```
src/main/java/ru/osu/assistant
├── App.java                 точка входа: запуск окна и выбор нейросети
├── ui/                      окна JavaFX: MainWindow, BaseTab и четыре вкладки, ячейки таблиц
├── model/                   классы данных: Lesson, LessonPlan, Question, Assignment, Submission, CheckResult, enum-ы
├── repository/              работа с SQLite через JDBC: Database, BaseRepository<T> и три репозитория
├── service/                 сервисы Spring: LessonPlanService, QuestionService, CheckService, MetricsService
├── ai/                      LlmClient, MockLlmClient, ClaudeLlmClient, PromptBuilder, LlmException
├── checker/                 Checker → TestChecker, AiChecker → EssayChecker, ProblemChecker; CheckerFactory
└── rest/                    ApiController — REST-сервис со статистикой
build-exe.cmd                сборка папки с exe-файлом (dist\TeacherAssistant)
packaging/icon.ico           значок exe-файла
src/main/resources
├── application.properties   настройки
├── fxml/                    разметка главного окна и вкладок
├── css/style.css            оформление окна
├── images/icon.png          значок окна
└── prompts/                 шаблоны запросов к нейросети
```

## Где обязательные элементы ООП

| Тема | Где искать |
|---|---|
| Инкапсуляция | `model/*` — закрытые поля, геттеры и сеттеры с проверками (их сообщения видны под формой); ключ Anthropic закрыт внутри `ClaudeLlmClient`; поля вкладок `ui/*` закрыты, FXMLLoader заполняет их через `@FXML` |
| Наследование | `Checker` → `TestChecker`, `AiChecker` → `EssayChecker`, `ProblemChecker`; `BaseRepository<T>` → репозитории; `BaseTab` → четыре вкладки; `MainWindow extends Application`; `WrapTextCell`, `BadgeCell extends TableCell`; `LlmException extends Exception` |
| Полиморфизм | `LlmClient` (заглушка и Claude); `checker.check(...)` в `CheckService`; абстрактный `refresh()` в `BaseTab`; переопределение `toString()` (так `ComboBox` и `ListView` показывают объекты), `updateItem()`, `call()` у `Task` |
| Коллекции | `List`/`ArrayList`, `Map`/`HashMap`/`LinkedHashMap`, `Set`/`TreeSet`, `Map.Entry` — `TestChecker`, `QuestionsTab`, `HistoryTab`, `LessonPlanService`, `MetricsService` |
| Stream API | `MetricsService` (средние, максимум, фильтры), `LessonPlanService.getPlans()` (filter, sorted, collect), текст ответа Claude в `ClaudeLlmClient` |
| JDBC | `repository/*` — `DriverManager`, `PreparedStatement`, `ResultSet`, транзакция в `QuestionRepository.saveAll()` |
| Сервис Spring Boot | `service/*` с аннотацией `@Service`; вкладки `@Component` получают сервисы через конструктор; `MainWindow` запускает Spring и отдаёт его объекты FXMLLoader; `@Bean` в `App`; REST-сервис `ApiController` |

Подробный разбор каждой строки кода — в папке `docs`.

## План этапа 2

- локальная нейросеть Ollama, ограничение времени ответа и кнопка «Повторить»;
- загрузка работ студентов из нескольких .txt-файлов (имя файла — код работы);
- сохранение плана и вопросов в .txt и копирование в буфер обмена;
- учёт времени подготовки к занятию и расчёт процента экономии (критерий 4);
- история проверок, удаление записей;
- модульные тесты JUnit 5 (`TestCheckerTest`, `PromptBuilderTest`, `MetricsServiceTest`);
- итоговая сборка exe-файла и установщика.
