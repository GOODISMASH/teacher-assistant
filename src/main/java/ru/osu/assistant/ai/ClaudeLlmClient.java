package ru.osu.assistant.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.InternalServerException;
import com.anthropic.errors.NotFoundException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.BetaTextBlock;
import com.anthropic.models.beta.messages.MessageCreateParams;

import java.time.Duration;
import java.util.stream.Collectors;

// Клиент нейросети Claude от компании Anthropic.
// Запросы отправляет официальная библиотека Anthropic: она сама собирает запрос,
// передаёт его по защищённому соединению HTTPS и превращает ответ в объекты Java.
public class ClaudeLlmClient implements LlmClient {

    private static final long MAX_TOKENS = 16000;   // наибольшая длина ответа в токенах

    private final String apiKey;     // ключ из личного кабинета, наружу из класса не выдаётся
    private final String model;      // например, claude-opus-5-5
    private final String effort;     // насколько тщательно модель думает: low, medium или high
    private final AnthropicClient client;

    public ClaudeLlmClient(String apiKey, String model, String effort, int timeoutSeconds, String baseUrl) {
        this.apiKey = apiKey;
        this.model = model;
        this.effort = effort;
        this.client = AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                // если связь оборвалась или сервер перегружен, библиотека повторит запрос ещё один раз
                .maxRetries(1)
                .build();
    }

    @Override
    public String ask(String system, String user) throws LlmException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmException("Не задан ключ Anthropic: впишите строку anthropic.apiKey=ваш_ключ в файл config.properties");
        }

        // Запрос: модель, роль модели (system), сам вопрос, предел длины ответа и уровень усилия.
        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(MAX_TOKENS)
                .system(system)
                .addUserMessage(user)
                .outputConfig(BetaOutputConfig.builder()
                        .effort(BetaOutputConfig.Effort.of(effort))
                        .build())
                // если модель откажется отвечать, сервер сам попробует подходящую запасную модель
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
                .fallbacksDefault()
                .build();

        try {
            BetaMessage message = client.beta().messages().create(params);

            // Причина остановки refusal - модель отказалась отвечать (сработала защита Anthropic).
            if (message.stopReason().isPresent() && message.stopReason().get().equals(BetaStopReason.REFUSAL)) {
                throw new LlmException("Claude отказался отвечать на этот запрос. Измените формулировку и попробуйте ещё раз");
            }

            // В ответе несколько блоков: размышления модели (они приходят пустыми) и сам текст.
            // Оставляем только текстовые блоки и склеиваем их в одну строку.
            String text = message.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(BetaTextBlock::text)
                    .collect(Collectors.joining());
            if (text.isBlank()) {
                throw new LlmException("Claude прислал пустой ответ, попробуйте ещё раз");
            }
            return text;
        } catch (UnauthorizedException e) {
            throw new LlmException("Ключ Anthropic не подошёл (ошибка 401). Проверьте anthropic.apiKey в config.properties", e);
        } catch (PermissionDeniedException e) {
            throw new LlmException("Нет доступа к Claude (ошибка 403): у ключа нет прав или сервис недоступен в вашей сети", e);
        } catch (NotFoundException e) {
            throw new LlmException("Модель " + model + " не найдена (ошибка 404). Проверьте anthropic.model в настройках", e);
        } catch (RateLimitException e) {
            throw new LlmException("Слишком много запросов к Claude (ошибка 429). Подождите минуту и попробуйте снова", e);
        } catch (InternalServerException e) {
            throw new LlmException("Сервер Claude перегружен или временно не работает (ошибка "
                    + e.statusCode() + "). Попробуйте позже", e);
        } catch (AnthropicServiceException e) {
            // остальные ошибки сервера, например 400 - неправильный запрос
            throw new LlmException("Claude вернул ошибку " + e.statusCode() + ": " + e.getMessage(), e);
        } catch (AnthropicIoException e) {
            throw new LlmException("Нет связи с сервером Claude или он не ответил вовремя. Проверьте интернет", e);
        }
    }

    @Override
    public String getName() {
        return "Claude (" + model + ")";
    }
}
