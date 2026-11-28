package ru.osu.assistant.ai;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

// Собирает текст запроса к нейросети из шаблона.
// Шаблоны лежат в папке resources/prompts - их можно улучшать, не трогая Java-код.
@Component
public class PromptBuilder {

    // Читает шаблон name.txt и подставляет значения вместо меток вида {topic}.
    // Заменяются только известные метки, поэтому фигурные скобки в образце JSON остаются как есть.
    public String build(String name, Map<String, String> values) {
        String text = readTemplate(name);
        for (Map.Entry<String, String> entry : values.entrySet()) {
            text = text.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return text;
    }

    private String readTemplate(String name) {
        String path = "/prompts/" + name + ".txt";
        try (InputStream in = getClass().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Не найден шаблон запроса " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать шаблон " + path, e);
        }
    }
}
