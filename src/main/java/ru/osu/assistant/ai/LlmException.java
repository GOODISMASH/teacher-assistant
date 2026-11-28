package ru.osu.assistant.ai;

// Ошибка при обращении к нейросети: нет сети, неверный ключ, слишком долгий ответ и т. п.
public class LlmException extends Exception {

    public LlmException(String message) {
        super(message);
    }

    public LlmException(String message, Throwable cause) {
        super(message, cause);
    }
}
