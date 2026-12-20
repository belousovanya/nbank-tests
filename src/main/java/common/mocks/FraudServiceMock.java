package common.mocks;

import api.models.FraudCheckRequest;
import api.models.FraudCheckResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.common.ConsoleNotifier;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import lombok.Getter;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

public class FraudServiceMock {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final WireMockServer server;
    private final String endpoint;

    // ответ, который мок отдаёт банку
    @Getter
    private final FraudCheckResponse response;

    public FraudServiceMock(int port, String endpoint, FraudCheckResponse response) {
        this.server = new WireMockServer(wireMockConfig().port(port).notifier(new ConsoleNotifier(true)));
        this.endpoint = endpoint;
        this.response = response;
    }

    public void start(FraudServiceBehavior behavior) {
        server.start();
        server.stubFor(post(urlPathEqualTo(endpoint)).willReturn(behavior.stubFor(response)));
    }

    public void stop() {
        server.stop();
    }

    // запросы, которые банк прислал на проверку
    public List<FraudCheckRequest> getRequests() {
        return server.findAll(postRequestedFor(urlPathEqualTo(endpoint))).stream()
                .map(FraudServiceMock::toModel)
                .toList();
    }

    private static FraudCheckRequest toModel(LoggedRequest request) {
        try {
            return MAPPER.readValue(request.getBodyAsString(), FraudCheckRequest.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Банк прислал в Fraud Service непонятный запрос: " + request.getBodyAsString(), e);
        }
    }
}
