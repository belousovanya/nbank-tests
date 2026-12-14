package iteration2.api;

import api.dao.AccountDao;
import api.dao.TransactionDao;
import api.dao.TransactionType;
import api.dao.comparison.DaoAndModelAssertions;
import api.generators.RandomData;
import api.models.AccountResponse;
import api.models.CreateUserRequest;
import api.models.DepositRequest;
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
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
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

    @ParameterizedTest
    @ValueSource(doubles = {0.01, 4999.99, 5000})
    public void userCanDepositValidAmount(double amount) {
        DepositRequest depositRequest = DepositRequest.builder()
                .id(accountId)
                .balance(BigDecimal.valueOf(amount))
                .build();

        AccountResponse depositResponse = new ValidatedRequests(userSpec)
                .<AccountResponse>request(Endpoint.DEPOSIT)
                .post(depositRequest);

        softly.assertThat(depositResponse.getBalance())
                .isEqualByComparingTo(depositRequest.getBalance());

        List<AccountResponse> accounts = userSteps.getAccounts();

        softly.assertThat(accounts.get(0).getBalance())
                .isEqualByComparingTo(depositRequest.getBalance());

        AccountDao accountDao = DataBaseSteps.getAccountById(accountId);
        softly.assertThat(accountDao.getBalance())
                .isEqualByComparingTo(depositRequest.getBalance());
        DaoAndModelAssertions.assertThat(depositResponse, accountDao).match();

        List<TransactionDao> transactions = DataBaseSteps.getTransactionsByAccountId(accountId);
        assertThat(transactions).hasSize(1);
        TransactionDao deposit = transactions.getFirst();
        softly.assertThat(deposit.getType()).isEqualTo(TransactionType.DEPOSIT.name());
        softly.assertThat(deposit.getAmount()).isEqualByComparingTo(depositRequest.getBalance());
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -0.01})
    public void userCanNotDepositInvalidAmount(double amount) {
        checkDepositIsRejected(BigDecimal.valueOf(amount));
    }

    @Test
    @Disabled("Баг бэкенда: депозит больше 5000 принимается")
    @Bug("POST /accounts/deposit с суммой 5000.01 возвращает 200 и зачисляет деньги, ожидаем 400 (лимит депозита 5000)")
    public void userCanNotDepositMoreThanMaxAmount() {
        checkDepositIsRejected(AccountLimits.MAX_DEPOSIT.add(AccountLimits.MIN_AMOUNT));
    }

    private void checkDepositIsRejected(BigDecimal amount) {
        DepositRequest depositRequest = DepositRequest.builder()
                .id(accountId)
                .balance(amount)
                .build();

        new CrudRequester(userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnsBadRequest())
                .post(depositRequest);

        List<AccountResponse> accounts = userSteps.getAccounts();

        softly.assertThat(accounts.get(0).getBalance())
                .isEqualByComparingTo(BigDecimal.ZERO);

        assertAccountUnchanged(accountId);
    }

    @Test
    public void userCannotDepositToAnotherUsersAccount() {
        CreateUserRequest anotherUser = AdminSteps.createUser();
        RequestSpecification anotherUserSpec = RequestSpecs.authAsUser(anotherUser.getUsername(), anotherUser.getPassword());
        UserSteps anotherUserSteps = new UserSteps(anotherUserSpec);
        int anotherAccountId = anotherUserSteps.createAccount().getId();

        DepositRequest depositRequest = DepositRequest.builder()
                .id(anotherAccountId)
                .balance(RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT))
                .build();

        new CrudRequester(userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnsForbidden())
                .post(depositRequest);

        List<AccountResponse> accounts = anotherUserSteps.getAccounts();

        softly.assertThat(accounts.get(0).getBalance())
                .isEqualByComparingTo(BigDecimal.ZERO);

        assertAccountUnchanged(anotherAccountId);
    }

    @Test
    public void userCannotDepositToNonexistentAccount() {
        int nonexistentAccountId = ThreadLocalRandom.current().nextInt(NONEXISTENT_ACCOUNT_ID_MIN, Integer.MAX_VALUE);

        DepositRequest depositRequest = DepositRequest.builder()
                .id(nonexistentAccountId)
                .balance(RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT))
                .build();

        new CrudRequester(userSpec, Endpoint.DEPOSIT, ResponseSpecs.requestReturnsForbidden())
                .post(depositRequest);

        List<AccountResponse> accounts = userSteps.getAccounts();

        softly.assertThat(accounts.get(0).getBalance())
                .isEqualByComparingTo(BigDecimal.ZERO);

        assertAccountUnchanged(accountId);
        softly.assertThat(DataBaseSteps.getAccountById(nonexistentAccountId)).isNull();
    }

    private void assertAccountUnchanged(int accountId) {
        AccountDao accountDao = DataBaseSteps.getAccountById(accountId);
        softly.assertThat(accountDao.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        softly.assertThat(DataBaseSteps.getTransactionsByAccountId(accountId)).isEmpty();
    }
}