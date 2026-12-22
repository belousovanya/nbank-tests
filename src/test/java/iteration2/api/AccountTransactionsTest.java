package iteration2.api;

import api.generators.RandomData;
import api.models.CreateUserRequest;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.AccountLimits;
import common.annotations.Bug;
import io.qameta.allure.Issue;
import io.restassured.specification.RequestSpecification;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class AccountTransactionsTest {
    private RequestSpecification userSpec;
    private int accountId;

    @BeforeEach
    public void prepareAccountWithDeposit() {
        userSpec = createUserSpec();
        UserSteps userSteps = new UserSteps(userSpec);
        accountId = userSteps.createAccount().getId();
        userSteps.deposit(accountId, RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT));
    }

    @Test
    @DisplayName("Пользователь может получить транзакции своего счёта")
    // Баг-трекер: https://github.com/belousovanya/nbank-tests/issues/38
    @Issue("38")
    @Disabled("Баг бэкенда: список транзакций своего счёта не отдаётся (образ with_fraud_check_with_swagger_fix)")
    @Bug("GET /accounts/{accountId}/transactions для своего счёта возвращает 500, ожидаем 200 и список транзакций")
    public void userCanGetOwnTransactions() {
        new CrudRequester(userSpec, Endpoint.ACCOUNT_TRANSACTIONS, ResponseSpecs.requestReturnsOK())
                .get(accountId)
                .body("size()", Matchers.is(1));
    }

    @Test
    @DisplayName("Пользователь не может получить транзакции чужого счёта")
    public void userCannotGetAnotherUsersTransactions() {
        new CrudRequester(createUserSpec(), Endpoint.ACCOUNT_TRANSACTIONS, ResponseSpecs.requestReturnsForbidden())
                .get(accountId);
    }

    private static RequestSpecification createUserSpec() {
        CreateUserRequest user = AdminSteps.createUser();
        return RequestSpecs.authAsUser(user.getUsername(), user.getPassword());
    }
}
