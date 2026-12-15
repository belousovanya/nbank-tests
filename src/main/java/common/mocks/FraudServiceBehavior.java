package common.mocks;

import api.configs.Config;
import api.models.FraudCheckResponse;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Fault;
import lombok.AllArgsConstructor;

import java.util.function.Function;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;

@AllArgsConstructor
public enum FraudServiceBehavior {
    // отвечает сразу
    RESPONDS(response -> ResponseDefinitionBuilder.okForJson(response)),

    // отвечает позже, чем банк готов ждать
    TIMEOUT(response -> ResponseDefinitionBuilder.okForJson(response)
            .withFixedDelay(Integer.parseInt(Config.getProperty("fraudService.mock.timeoutMs")))),

    // обрывает соединение, не ответив
    CONNECTION_ERROR(response -> aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)),

    // отвечает 500
    SERVER_ERROR(response -> serverError());

    private final Function<FraudCheckResponse, ResponseDefinitionBuilder> stub;

    ResponseDefinitionBuilder stubFor(FraudCheckResponse response) {
        return stub.apply(response);
    }
}
