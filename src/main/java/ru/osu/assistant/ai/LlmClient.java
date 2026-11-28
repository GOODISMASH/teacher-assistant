package ru.osu.assistant.ai;

// Общий интерфейс для любой нейросети.
// Сервисы знают только про него, а не про Claude или заглушку.
public interface LlmClient {

    // Отправить запрос и получить текст ответа.
    // system - роль модели, user - сам запрос.
    String ask(String system, String user) throws LlmException;

    // Название нейросети для заголовка окна.
    String getName();
}
