package ru.osu.assistant;

import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import ru.osu.assistant.ai.ClaudeLlmClient;
import ru.osu.assistant.ai.LlmClient;
import ru.osu.assistant.ai.MockLlmClient;
import ru.osu.assistant.ui.MainWindow;

// Точка входа в программу.
// main() открывает окно JavaFX (класс MainWindow), а окно при старте запускает Spring Boot.
// Spring Boot сам создаёт объекты сервисов, репозиториев и вкладок
// и передаёт их друг другу через конструкторы.
@SpringBootApplication
public class App {

    public static void main(String[] args) {
        // App специально не наследует Application: так программа запускается
        // и из IntelliJ IDEA, и из jar-файла без настройки модулей JavaFX.
        Application.launch(MainWindow.class, args);
    }

    // Какую нейросеть использовать, решает одна строка llm.provider в настройках.
    // Сервисы получают готовый объект типа LlmClient и не знают, какой класс за ним стоит.
    @Bean
    public LlmClient llmClient(Environment env) {
        String provider = env.getProperty("llm.provider", "mock");
        switch (provider) {
            case "claude":
                return new ClaudeLlmClient(
                        env.getProperty("anthropic.apiKey", ""),
                        env.getProperty("anthropic.model", "claude-opus-5-5"),
                        env.getProperty("anthropic.effort", "medium"),
                        env.getProperty("request.timeoutSeconds", Integer.class, 120),
                        env.getProperty("anthropic.baseUrl", "https://api.anthropic.com"));
            default:
                return new MockLlmClient();
        }
    }

    // Когда Spring Boot запустился, пишем в консоль адрес REST-сервиса.
    @EventListener
    public void printAddress(ApplicationReadyEvent event) {
        String port = event.getApplicationContext().getEnvironment().getProperty("server.port", "8080");
        System.out.println("Ассистент запущен. REST-сервис со статистикой: http://localhost:" + port + "/api/stats");
    }
}
