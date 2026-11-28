package ru.osu.assistant.ui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import ru.osu.assistant.App;
import ru.osu.assistant.ai.LlmClient;

import java.io.IOException;
import java.net.BindException;

// Главное окно. В init() запускаем Spring, в start() показываем окно, в stop() всё закрываем.
public class MainWindow extends Application {

    private ConfigurableApplicationContext context;
    private String startError;   // причина, если Spring Boot не запустился

    @Override
    public void init() {
        try {
            context = SpringApplication.run(App.class);
        } catch (Exception e) {
            startError = findCause(e);
        }
    }

    @Override
    public void start(Stage stage) throws IOException {
        if (startError != null) {
            showStartError();
            return;
        }
        FXMLLoader loader = new FXMLLoader(MainWindow.class.getResource("/fxml/main-window.fxml"));
        // контроллеры вкладок берём у Spring, чтобы в них уже были сервисы
        loader.setControllerFactory(type -> context.getBean(type));
        Parent root = loader.load();

        context.getBean(HistoryTab.class).setHostServices(getHostServices());

        Scene scene = new Scene(root, 1180, 780);
        scene.getStylesheets().add(MainWindow.class.getResource("/css/style.css").toExternalForm());

        LlmClient llm = context.getBean(LlmClient.class);
        stage.setTitle("AI-ассистент преподавателя — " + llm.getName());
        stage.getIcons().add(new Image(MainWindow.class.getResourceAsStream("/images/icon.png")));
        stage.setMinWidth(1000);
        stage.setMinHeight(660);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        if (context != null) {
            context.close();
        }
    }

    private void showStartError() {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("AI-ассистент преподавателя");
        alert.setHeaderText("Программа не запустилась");
        alert.setContentText(startError + "\n\nЕсли программа уже открыта, закройте вторую копию. "
                + "Если порт 8080 занят другой программой, укажите в config.properties другой, например server.port=8081");
        alert.showAndWait();
        Platform.exit();
    }

    // Spring оборачивает ошибку в несколько исключений, настоящая причина - последняя в цепочке
    private String findCause(Throwable error) {
        while (error.getCause() != null) {
            error = error.getCause();
        }
        if (error instanceof BindException) {
            return "Порт для REST-сервиса уже занят.";
        }
        return "Причина: " + error.getMessage();
    }
}
