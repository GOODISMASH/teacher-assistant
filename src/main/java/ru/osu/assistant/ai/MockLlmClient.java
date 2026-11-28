package ru.osu.assistant.ai;

// Заглушка вместо настоящей нейросети: работает без интернета и без ключей.
// Нужна, чтобы делать и показывать программу, пока Claude не подключён.
// Ответы заготовлены заранее, но в них подставляются тема и длительность из запроса.
public class MockLlmClient implements LlmClient {

    // Заготовки вопросов для семинара. Вместо {topic} подставляется тема занятия.
    private static final String[] QUESTION_TEMPLATES = {
            "Что понимается под темой «{topic}» и почему она важна для специалиста?",
            "Какие основные понятия и термины связаны с темой «{topic}»?",
            "Приведите пример из практики, где применяется тема «{topic}».",
            "Сравните два разных подхода в рамках темы «{topic}». В чём их плюсы и минусы?",
            "Какие типичные ошибки допускают при изучении темы «{topic}» и как их избежать?",
            "Как тема «{topic}» связана с ранее изученным материалом курса?",
            "Согласны ли вы, что без темы «{topic}» не обойтись в будущей профессии? Аргументируйте.",
            "Какие вопросы по теме «{topic}» до сих пор остаются спорными?",
            "Как бы вы объяснили тему «{topic}» человеку без специальной подготовки?",
            "Какие источники вы бы посоветовали для самостоятельного изучения темы «{topic}»?"
    };

    // небольшая пауза, как будто нейросеть думает
    private static final int DELAY_MS = 1200;

    @Override
    public String ask(String system, String user) {
        try {
            Thread.sleep(DELAY_MS);
        } catch (InterruptedException e) {
            // если паузу прервали, просто отвечаем сразу
        }
        // по тексту запроса понимаем, какой шаблон к нам пришёл
        if (user.contains("Тема эссе:")) {
            return essayAnswer(user);
        }
        if (user.contains("Условие задачи:")) {
            return problemAnswer(user);
        }
        if (user.contains("Составь план занятия")) {
            return planAnswer(user);
        }
        return questionsAnswer(user);
    }

    @Override
    public String getName() {
        return "Заглушка";
    }

    private String planAnswer(String prompt) {
        String topic = findValue(prompt, "Тема:");
        int duration = (int) toNumber(findValue(prompt, "Длительность:"), 90);
        // делим время занятия на этапы
        int start = duration / 10;
        int practice = duration / 4;
        int summary = duration / 10;
        int main = duration - start - practice - summary;

        String plan = """
                1. Цель и задачи занятия
                Цель: разобрать тему «{topic}» и закрепить её на практике.
                Задачи: повторить базовые понятия, разобрать примеры, выполнить практическое задание.

                2. Ход занятия ({duration} мин)
                - Организационный момент, проверка готовности - {start} мин
                - Объяснение нового материала с примерами - {main} мин
                - Практическая работа в парах - {practice} мин
                - Подведение итогов, выдача домашнего задания - {summary} мин

                3. Вопросы для обсуждения
                1) Что понимается под темой «{topic}»?
                2) Какие основные понятия связаны с этой темой?
                3) Где эта тема применяется на практике?
                4) Какие ошибки встречаются чаще всего?
                5) Как тема связана с ранее изученным материалом?

                4. Практическое задание
                Разобрать пример по теме «{topic}», затем выполнить похожее задание самостоятельно.

                5. Домашнее задание
                Подготовить краткий конспект по теме и решить 2-3 задачи на закрепление.

                6. Литература
                Конспект лекций и основной учебник по дисциплине.
                """;
        return plan.replace("{topic}", topic)
                .replace("{duration}", String.valueOf(duration))
                .replace("{start}", String.valueOf(start))
                .replace("{main}", String.valueOf(main))
                .replace("{practice}", String.valueOf(practice))
                .replace("{summary}", String.valueOf(summary));
    }

    private String questionsAnswer(String prompt) {
        String topic = findValue(prompt, "Тема:");
        int count = (int) toNumber(findValue(prompt, "Количество вопросов:"), 7);
        StringBuilder answer = new StringBuilder();
        for (int i = 0; i < count; i++) {
            String template = QUESTION_TEMPLATES[i % QUESTION_TEMPLATES.length];
            answer.append(i + 1).append(". ").append(template.replace("{topic}", topic)).append("\n");
        }
        return answer.toString();
    }

    private String essayAnswer(String prompt) {
        double maxScore = toNumber(findValue(prompt, "Максимальный общий балл:"), 10);
        String essay = textBetween(prompt, "Текст эссе:", "Оцени эссе");
        int words = essay.isBlank() ? 0 : essay.trim().split("\\s+").length;
        // заглушка не понимает смысл текста, поэтому оценивает только объём:
        // 150 слов и больше - полный балл
        long total = Math.round(Math.min(maxScore, maxScore * words / 150.0));
        return "{\"scores\": {\"объём текста\": " + total + "}, \"total\": " + total
                + ", \"comment\": \"Объём эссе: " + words + " слов.\"}";
    }

    // за неверный ответ - половина максимального балла, комментария к решению нет
    private String problemAnswer(String prompt) {
        double maxScore = toNumber(findValue(prompt, "Максимальный балл:"), 10);
        return "{\"score\": " + (maxScore / 2) + "}";
    }

    // Ищет в запросе строку, которая начинается с метки (например, "Тема:"), и возвращает её продолжение.
    private String findValue(String text, String label) {
        for (String line : text.split("\n")) {
            if (line.startsWith(label)) {
                return line.substring(label.length()).trim();
            }
        }
        return "";
    }

    // Возвращает кусок текста между двумя метками.
    private String textBetween(String text, String from, String to) {
        int start = text.indexOf(from);
        if (start == -1) {
            return "";
        }
        start = start + from.length();
        int end = text.indexOf(to, start);
        if (end == -1) {
            return text.substring(start);
        }
        return text.substring(start, end);
    }

    // Берёт число из начала строки: "90 минут" -> 90. Если числа нет - значение по умолчанию.
    private double toNumber(String text, double defaultValue) {
        try {
            return Double.parseDouble(text.split(" ")[0]);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
