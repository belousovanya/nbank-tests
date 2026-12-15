package common.extensions;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.common.ConsoleNotifier;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import common.annotations.FraudCheckMock;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Locale;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;

public class FraudCheckWireMockExtension implements BeforeEachCallback, AfterEachCallback {
    private WireMockServer wireMockServer;

    @Override
    public void beforeEach(ExtensionContext context) {
        // Шаг 1: ищем @FraudCheckMock на методе, а если там нет — на классе
        FraudCheckMock mockConfig = context.getTestMethod()
                .map(method -> method.getAnnotation(FraudCheckMock.class))
                .orElseGet(() -> context.getTestClass()
                        .map(clazz -> clazz.getAnnotation(FraudCheckMock.class))
                        .orElse(null));

        // Шаг 2: аннотация есть — поднимаем мок, нет — банк пойдёт в настоящий сервис
        if (mockConfig != null) {
            setupWireMock(mockConfig);
        }
    }

    private void setupWireMock(FraudCheckMock config) {
        // Шаг 3: запускаем HTTP-сервер на машине, где идут тесты
        // ConsoleNotifier(true) печатает в лог запросы, которые банк присылает в мок
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig()
                .port(config.port())
                .notifier(new ConsoleNotifier(true)));
        wireMockServer.start();
        WireMock.configureFor("0.0.0.0", config.port());

        // Шаг 4: собираем тело ответа в том же формате, что у настоящего Fraud Service.
        // Locale.US нужен, чтобы %.1f дал 0.2, а не 0,2 (с запятой JSON невалидный)
        String responseBody = String.format(Locale.US, "{\n" +
                        "  \"status\": \"%s\",\n" +
                        "  \"decision\": \"%s\",\n" +
                        "  \"riskScore\": %.1f,\n" +
                        "  \"reason\": \"%s\",\n" +
                        "  \"requiresManualReview\": %s,\n" +
                        "  \"additionalVerificationRequired\": %s\n" +
                        "}",
                config.status(),
                config.decision(),
                config.riskScore(),
                config.reason(),
                config.requiresManualReview(),
                config.additionalVerificationRequired());

        // Шаг 5: заглушка — на POST по этому пути вернуть 200 и наш JSON
        stubFor(post(urlPathMatching(config.endpoint()))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(responseBody)));
    }

    @Override
    public void afterEach(ExtensionContext context) {
        // Шаг 6: гасим сервер, чтобы освободить порт для следующего теста
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }
}
