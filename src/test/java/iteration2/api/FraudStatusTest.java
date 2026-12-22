package iteration2.api;

import api.generators.RandomData;
import api.models.CreateUserRequest;
import api.models.FraudStatusResponse;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.ValidatedRequests;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.AccountLimits;
import common.BaseTest;
import common.helpers.StepLogger;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class FraudStatusTest extends BaseTest {
    private static final String NO_CHECK_REQUIRED = "NO_FRAUD_CHECK_REQUIRED";
    private static final long NONEXISTENT_TRANSACTION_ID = Long.MAX_VALUE;

    private RequestSpecification userSpec;
    private long transactionId;

    @BeforeEach
    public void prepareTransaction() {
        userSpec = createUserSpec();
        UserSteps userSteps = new UserSteps(userSpec);
        int accountId = userSteps.createAccount().getId();
        userSteps.deposit(accountId, RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT));
        transactionId = DataBaseSteps.getTransactionsByAccountId(accountId).getFirst().getId();
    }

    @Test
    @DisplayName("Депозиту не нужна проверка на мошенничество")
    public void depositDoesNotRequireFraudCheck() {
        FraudStatusResponse response = new ValidatedRequests(userSpec)
                .<FraudStatusResponse>request(Endpoint.FRAUD_STATUS)
                .get(transactionId);

        StepLogger.log("Проверить статус транзакции", () -> {
            softly.assertThat(response.getTransactionId()).isEqualTo(transactionId);
            softly.assertThat(response.getStatus()).isEqualTo(NO_CHECK_REQUIRED);
        });
    }

    @Test
    @DisplayName("Пользователь не может узнать статус чужой транзакции")
    public void userCannotGetStatusOfAnotherUsersTransaction() {
        new CrudRequester(createUserSpec(), Endpoint.FRAUD_STATUS, ResponseSpecs.requestReturnsForbidden())
                .get(transactionId);
    }

    @Test
    @DisplayName("Пользователь не может узнать статус несуществующей транзакции")
    public void userCannotGetStatusOfNonexistentTransaction() {
        new CrudRequester(userSpec, Endpoint.FRAUD_STATUS, ResponseSpecs.requestReturnsNotFound())
                .get(NONEXISTENT_TRANSACTION_ID);
    }

    private static RequestSpecification createUserSpec() {
        CreateUserRequest user = AdminSteps.createUser();
        return RequestSpecs.authAsUser(user.getUsername(), user.getPassword());
    }
}
