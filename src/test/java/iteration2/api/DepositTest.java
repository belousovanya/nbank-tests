package iteration2.api;

import api.dao.AccountDao;
import api.dao.TransactionDao;
import api.dao.TransactionType;
import api.dao.comparison.DaoAndModelAssertions;
import api.generators.RandomData;
import api.models.AccountResponse;
import api.models.CreateUserRequest;
import api.models.DepositRequest;
import api.models.DepositResponse;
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
import common.annotations.Bug;
import common.helpers.StepLogger;
import io.qameta.allure.Issue;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

public class DepositTest extends BaseTest {
    private static final int NONEXISTENT_ACCOUNT_ID_MIN = 1_000_000;

    private RequestSpecification userSpec;
    private UserSteps userSteps;
    private int accountId;

    @BeforeEach
    public void prepareUserAndAccount() {
        CreateUserRequest user = AdminSteps.createUser();
        userSpec = RequestSpecs.authAsUser(user.getUsername(), user.getPassword());
        userSteps = new UserSteps(userSpec);
        accountId = userSteps.createAccount().getId();
    }

    @DisplayName("Пользователь может внести депозит")
    @ParameterizedTest(name = "[{index}] сумма {0}")
    @ValueSource(doubles = {0.01, 4999.99, 5000})
    public void userCanDepositValidAmount(double amount) {
        DepositRequest depositRequest = DepositRequest.builder()
                .accountId(accountId)
                .amount(BigDecimal.valueOf(amount))
                .build();

        DepositResponse depositResponse = new ValidatedRequests(userSpec)
                .<DepositResponse>request(Endpoint.DEPOSIT)
                .post(depositRequest);

        StepLogger.log("Проверить баланс в ответе", () -> {
            softly.assertThat(depositResponse.getBalance())
                    .isEqualByComparingTo(depositRequest.getAmount());
        });

        List<AccountResponse> accounts = userSteps.getAccounts();

        StepLogger.log("Проверить баланс через API", () -> {
            softly.assertThat(accounts.get(0).getBalance())
                    .isEqualByComparingTo(depositRequest.getAmount());
        });

        AccountDao accountDao = DataBaseSteps.getAccountById(accountId);
        StepLogger.log("Проверить баланс в БД", () -> {
            softly.assertThat(accountDao.getBalance())
                    .isEqualByComparingTo(depositRequest.getAmount());
        });
        StepLogger.log("Сверить ответ на депозит со счётом в БД",
                () -> DaoAndModelAssertions.assertThat(depositResponse, accountDao).match());

        List<TransactionDao> transactions = DataBaseSteps.getTransactionsByAccountId(accountId);
        StepLogger.log("Проверить, что в БД одна транзакция депозита", () -> {
            assertThat(transactions).hasSize(1);
            TransactionDao deposit = transactions.getFirst();
            softly.assertThat(deposit.getType()).isEqualTo(TransactionType.DEPOSIT.name());
            softly.assertThat(deposit.getAmount()).isEqualByComparingTo(depositRequest.getAmount());
        });
    }

    @DisplayName("Пользователь не может внести депозит с недопустимой суммой")
    @ParameterizedTest(name = "[{index}] сумма {0}")
    @ValueSource(doubles = {0, -0.01})
    public void userCanNotDepositInvalidAmount(double amount) {
        checkDepositIsRejected(BigDecimal.valueOf(amount));
    }

    @Test
    @DisplayName("Пользователь не может внести депозит больше максимальной суммы")
    // Баг-трекер: https://github.com/belousovanya/nbank-tests/issues/34
    @Issue("34")
    @Disabled("Баг бэкенда: депозит больше 5000 принимается")
    @Bug("POST /accounts/deposit с суммой 5000.01 возвращает 200 и зачисляет деньги, ожидаем 400 (лимит депозита 5000)")
    public void userCanNotDepositMoreThanMaxAmount() {
        checkDepositIsRejected(AccountLimits.MAX_DEPOSIT.add(AccountLimits.MIN_AMOUNT));
    }

    private void checkDepositIsRejected(BigDecimal amount) {
        DepositRequest depositRequest = DepositRequest.builder()
                .accountId(accountId)
                .amount(amount)
                .build();

        new CrudRequester(userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnsBadRequest())
                .post(depositRequest);

        List<AccountResponse> accounts = userSteps.getAccounts();

        StepLogger.log("Проверить через API, что баланс не изменился", () -> {
            softly.assertThat(accounts.get(0).getBalance())
                    .isEqualByComparingTo(BigDecimal.ZERO);
        });

        assertAccountUnchanged(accountId);
    }

    @Test
    @DisplayName("Пользователь не может внести депозит на чужой счёт")
    public void userCannotDepositToAnotherUsersAccount() {
        CreateUserRequest anotherUser = AdminSteps.createUser();
        RequestSpecification anotherUserSpec = RequestSpecs.authAsUser(anotherUser.getUsername(), anotherUser.getPassword());
        UserSteps anotherUserSteps = new UserSteps(anotherUserSpec);
        int anotherAccountId = anotherUserSteps.createAccount().getId();

        DepositRequest depositRequest = DepositRequest.builder()
                .accountId(anotherAccountId)
                .amount(RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT))
                .build();

        new CrudRequester(userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnsForbidden())
                .post(depositRequest);

        List<AccountResponse> accounts = anotherUserSteps.getAccounts();

        StepLogger.log("Проверить через API, что баланс не изменился", () -> {
            softly.assertThat(accounts.get(0).getBalance())
                    .isEqualByComparingTo(BigDecimal.ZERO);
        });

        assertAccountUnchanged(anotherAccountId);
    }

    @Test
    @DisplayName("Пользователь не может внести депозит на несуществующий счёт")
    public void userCannotDepositToNonexistentAccount() {
        int nonexistentAccountId = ThreadLocalRandom.current().nextInt(NONEXISTENT_ACCOUNT_ID_MIN, Integer.MAX_VALUE);

        DepositRequest depositRequest = DepositRequest.builder()
                .accountId(nonexistentAccountId)
                .amount(RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT))
                .build();

        new CrudRequester(userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnsForbidden())
                .post(depositRequest);

        List<AccountResponse> accounts = userSteps.getAccounts();

        StepLogger.log("Проверить через API, что баланс не изменился", () -> {
            softly.assertThat(accounts.get(0).getBalance())
                    .isEqualByComparingTo(BigDecimal.ZERO);
        });

        assertAccountUnchanged(accountId);
        StepLogger.log("Проверить, что счёта нет в БД", () -> {
            softly.assertThat(DataBaseSteps.getAccountById(nonexistentAccountId)).isNull();
        });
    }

    private void assertAccountUnchanged(int accountId) {
        StepLogger.log("Проверить, что счёт в БД не изменился", () -> {
            AccountDao accountDao = DataBaseSteps.getAccountById(accountId);
            softly.assertThat(accountDao.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
            softly.assertThat(DataBaseSteps.getTransactionsByAccountId(accountId)).isEmpty();
        });
    }
}