package iteration2.api;

import api.models.BaseModel;
import api.models.CreateUserRequest;
import api.models.CustomerNameRequest;
import api.models.DepositRequest;
import api.models.TransferRequest;
import api.generators.RandomModelGenerator;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

/**
 * Без заголовка Authorization бэкенд должен отвечать 401 на любой запрос, кроме логина.
 */
public class UnauthorizedAccessTest {
    private static final long ANY_ID = 1;

    @DisplayName("Без авторизации нельзя получить данные")
    @ParameterizedTest(name = "[{index}] GET {0}")
    @EnumSource(value = Endpoint.class, names = {"GET_PROFILE", "ADMIN_ALL_USERS", "CUSTOMER_ACCOUNTS"})
    public void unauthorizedUserCannotGetData(Endpoint endpoint) {
        unauthorizedRequest(endpoint).get();
    }

    @DisplayName("Без авторизации нельзя получить данные по id")
    @ParameterizedTest(name = "[{index}] GET {0}")
    @EnumSource(value = Endpoint.class, names = {"ACCOUNT_TRANSACTIONS", "FRAUD_STATUS"})
    public void unauthorizedUserCannotGetDataById(Endpoint endpoint) {
        unauthorizedRequest(endpoint).get(ANY_ID);
    }

    public static Stream<Arguments> postRequests() {
        return Stream.of(
                Arguments.of(Endpoint.ADMIN_USER, RandomModelGenerator.generate(CreateUserRequest.class)),
                Arguments.of(Endpoint.DEPOSIT, new DepositRequest()),
                Arguments.of(Endpoint.TRANSFER, new TransferRequest()),
                Arguments.of(Endpoint.TRANSFER_WITH_FRAUD_CHECK, new TransferRequest())
        );
    }

    @DisplayName("Без авторизации нельзя отправить данные")
    @ParameterizedTest(name = "[{index}] POST {0}")
    @MethodSource("postRequests")
    public void unauthorizedUserCannotPostData(Endpoint endpoint, BaseModel body) {
        unauthorizedRequest(endpoint).post(body);
    }

    @Test
    @DisplayName("Без авторизации нельзя создать счёт")
    public void unauthorizedUserCannotCreateAccount() {
        unauthorizedRequest(Endpoint.ACCOUNTS).post();
    }

    @Test
    @DisplayName("Без авторизации нельзя сменить имя")
    public void unauthorizedUserCannotChangeName() {
        unauthorizedRequest(Endpoint.UPDATE_PROFILE).put(RandomModelGenerator.generate(CustomerNameRequest.class));
    }

    @Test
    @DisplayName("Без авторизации нельзя удалить пользователя")
    public void unauthorizedUserCannotDeleteUser() {
        unauthorizedRequest(Endpoint.ADMIN_DELETE_USER).delete(ANY_ID);
    }

    private CrudRequester unauthorizedRequest(Endpoint endpoint) {
        return new CrudRequester(RequestSpecs.unauthSpec(), endpoint, ResponseSpecs.requestReturnsUnauthorized());
    }
}
