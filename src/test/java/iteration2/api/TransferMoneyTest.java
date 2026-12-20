package iteration2.api;

import api.dao.TransactionDao;
import api.dao.TransactionType;
import common.AccountLimits;
import common.BaseTest;
import api.generators.RandomData;
import common.helpers.StepLogger;
import io.restassured.specification.RequestSpecification;
import api.models.AccountResponse;
import api.models.CreateUserRequest;
import api.models.TransferRequest;
import api.models.TransferResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.ValidatedRequests;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class TransferMoneyTest extends BaseTest {
    private RequestSpecification senderUserSpec;
    private UserSteps senderSteps;
    private int senderAccountId;

    private UserSteps receiverSteps;
    private int receiverAccountId;

    @BeforeEach
    public void prepareUserAndAccounts() {
        CreateUserRequest sender = AdminSteps.createUser();
        senderUserSpec = RequestSpecs.authAsUser(sender.getUsername(), sender.getPassword());
        senderSteps = new UserSteps(senderUserSpec);
        senderAccountId = senderSteps.createAccount().getId();

        CreateUserRequest receiver = AdminSteps.createUser();
        receiverSteps = new UserSteps(RequestSpecs.authAsUser(receiver.getUsername(), receiver.getPassword()));
        receiverAccountId = receiverSteps.createAccount().getId();
    }

    @Test
    @DisplayName("Пользователь может перевести деньги на счёт другого пользователя")
    public void userCanTransferValidAmountToAnotherUsersAccount() {
        BigDecimal initialBalance = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);
        BigDecimal transferAmount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, initialBalance);

        senderSteps.deposit(senderAccountId, initialBalance);

        new ValidatedRequests(senderUserSpec)
                .<TransferResponse>request(Endpoint.TRANSFER)
                .post(transferRequest(receiverAccountId, transferAmount));

        StepLogger.log("Проверить балансы через API", () -> {
            softly.assertThat(balanceOf(senderSteps)).isEqualByComparingTo(initialBalance.subtract(transferAmount));
            softly.assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(transferAmount);
        });

        assertTransferSaved(receiverAccountId, transferAmount,
                initialBalance.subtract(transferAmount), transferAmount);
    }

    @DisplayName("Пользователь может перевести граничную сумму")
    @ParameterizedTest(name = "[{index}] сумма {0}")
    @ValueSource(strings = {"0.01", "9999.99", "10000.00"})
    public void userCanTransferBoundaryAmount(BigDecimal transferAmount) {
        depositInChunks(transferAmount);

        StepLogger.log("Проверить баланс перед переводом", () -> {
            assertThat(balanceOf(senderSteps)).isEqualByComparingTo(transferAmount);
        });

        new ValidatedRequests(senderUserSpec)
                .<TransferResponse>request(Endpoint.TRANSFER)
                .post(transferRequest(receiverAccountId, transferAmount));

        StepLogger.log("Проверить балансы через API", () -> {
            softly.assertThat(balanceOf(senderSteps)).isEqualByComparingTo(BigDecimal.ZERO);
            softly.assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(transferAmount);
        });

        assertTransferSaved(receiverAccountId, transferAmount, BigDecimal.ZERO, transferAmount);
    }

    @DisplayName("Пользователь не может перевести недопустимую сумму")
    @ParameterizedTest(name = "[{index}] сумма {0}")
    @ValueSource(strings = {"0", "-0.01"})
    public void userCannotTransferInvalidAmount(BigDecimal transferAmount) {
        checkTransferIsRejected(transferAmount);
    }

    @Test
    @DisplayName("Пользователь не может перевести больше максимальной суммы")
    public void userCannotTransferMoreThanMaxAmount() {
        checkTransferIsRejected(AccountLimits.MAX_TRANSFER.add(AccountLimits.MIN_AMOUNT));
    }

    private void checkTransferIsRejected(BigDecimal transferAmount) {
        BigDecimal initialBalance = transferAmount.max(
                RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT));
        depositInChunks(initialBalance);

        StepLogger.log("Проверить баланс перед переводом", () -> {
            assertThat(balanceOf(senderSteps)).isEqualByComparingTo(initialBalance);
        });

        new CrudRequester(senderUserSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnsBadRequest())
                .post(transferRequest(receiverAccountId, transferAmount));

        StepLogger.log("Проверить балансы через API", () -> {
            softly.assertThat(balanceOf(senderSteps)).isEqualByComparingTo(initialBalance);
            softly.assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
        });

        assertTransferNotSaved(initialBalance);
    }

    @Test
    @DisplayName("Пользователь не может перевести больше, чем есть на счёте")
    public void userCannotTransferMoreThanAvailableBalance() {
        BigDecimal initialBalance = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);

        BigDecimal transferAmount = initialBalance.add(AccountLimits.MIN_AMOUNT);

        senderSteps.deposit(senderAccountId, initialBalance);

        new CrudRequester(senderUserSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnsBadRequest())
                .post(transferRequest(receiverAccountId, transferAmount));

        StepLogger.log("Проверить балансы через API", () -> {
            softly.assertThat(balanceOf(senderSteps)).isEqualByComparingTo(initialBalance);
            softly.assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
        });

        assertTransferNotSaved(initialBalance);
    }

    @Test
    @DisplayName("Пользователь не может перевести деньги с чужого счёта")
    public void userCannotTransferFromAnotherUsersAccount() {
        BigDecimal initialBalance = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);
        senderSteps.deposit(senderAccountId, initialBalance);

        CreateUserRequest stranger = AdminSteps.createUser();
        RequestSpecification strangerSpec = RequestSpecs.authAsUser(stranger.getUsername(), stranger.getPassword());

        new CrudRequester(strangerSpec, Endpoint.TRANSFER, ResponseSpecs.requestReturnsForbidden())
                .post(transferRequest(receiverAccountId, initialBalance));

        StepLogger.log("Проверить балансы через API", () -> {
            softly.assertThat(balanceOf(senderSteps)).isEqualByComparingTo(initialBalance);
            softly.assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
        });

        assertTransferNotSaved(initialBalance);
    }

    @Test
    @DisplayName("Пользователь может перевести деньги между своими счетами")
    public void userCanTransferBetweenOwnAccounts() {
        int secondOwnAccountId = senderSteps.createAccount().getId();

        BigDecimal initialBalance = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);
        BigDecimal transferAmount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, initialBalance);

        senderSteps.deposit(senderAccountId, initialBalance);

        new ValidatedRequests(senderUserSpec)
                .<TransferResponse>request(Endpoint.TRANSFER)
                .post(transferRequest(secondOwnAccountId, transferAmount));

        Map<Integer, BigDecimal> balancesByAccountId = senderSteps.getAccounts().stream()
                .collect(Collectors.toMap(AccountResponse::getId, AccountResponse::getBalance));

        StepLogger.log("Проверить балансы обоих счетов через API", () -> {
            softly.assertThat(balancesByAccountId.get(senderAccountId).setScale(AccountLimits.MONEY_SCALE, RoundingMode.HALF_UP))
                    .isEqualByComparingTo(initialBalance.subtract(transferAmount));
            softly.assertThat(balancesByAccountId.get(secondOwnAccountId).setScale(AccountLimits.MONEY_SCALE, RoundingMode.HALF_UP))
                    .isEqualByComparingTo(transferAmount);
        });

        assertTransferSaved(secondOwnAccountId, transferAmount,
                initialBalance.subtract(transferAmount), transferAmount);
    }

    @Test
    @DisplayName("Пользователь может перевести весь остаток")
    public void userCanTransferEntireBalance() {
        BigDecimal initialBalance = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);

        senderSteps.deposit(senderAccountId, initialBalance);

        new ValidatedRequests(senderUserSpec)
                .<TransferResponse>request(Endpoint.TRANSFER)
                .post(transferRequest(receiverAccountId, initialBalance));

        StepLogger.log("Проверить балансы через API", () -> {
            softly.assertThat(balanceOf(senderSteps)).isEqualByComparingTo(BigDecimal.ZERO);
            softly.assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(initialBalance);
        });

        assertTransferSaved(receiverAccountId, initialBalance, BigDecimal.ZERO, initialBalance);
    }

    private TransferRequest transferRequest(int receiverId, BigDecimal amount) {
        return TransferRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverId)
                .amount(amount)
                .build();
    }

    // За один депозит можно положить не больше MAX_DEPOSIT, поэтому пополняем частями
    private void depositInChunks(BigDecimal total) {
        BigDecimal remaining = total;
        while (remaining.signum() > 0) {
            BigDecimal chunk = remaining.min(AccountLimits.MAX_DEPOSIT);
            senderSteps.deposit(senderAccountId, chunk);
            remaining = remaining.subtract(chunk);
        }
    }

    private BigDecimal balanceOf(UserSteps steps) {
        return steps.getAccounts().get(0).getBalance().setScale(AccountLimits.MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private void assertTransferSaved(int receiverId, BigDecimal amount,
                                     BigDecimal expectedSenderBalance, BigDecimal expectedReceiverBalance) {
        StepLogger.log("Проверить, что перевод сохранился в БД", () -> {
            softly.assertThat(DataBaseSteps.getAccountById(senderAccountId).getBalance())
                    .isEqualByComparingTo(expectedSenderBalance);
            softly.assertThat(DataBaseSteps.getAccountById(receiverId).getBalance())
                    .isEqualByComparingTo(expectedReceiverBalance);

            TransactionDao transferOut = DataBaseSteps.getTransactionsByAccountId(senderAccountId).getLast();
            softly.assertThat(transferOut.getType()).isEqualTo(TransactionType.TRANSFER_OUT.name());
            softly.assertThat(transferOut.getAmount()).isEqualByComparingTo(amount);
            softly.assertThat(transferOut.getRelatedAccountId()).isEqualTo((long) receiverId);

            List<TransactionDao> receiverTransactions = DataBaseSteps.getTransactionsByAccountId(receiverId);
            assertThat(receiverTransactions).hasSize(1);
            TransactionDao transferIn = receiverTransactions.getFirst();
            softly.assertThat(transferIn.getType()).isEqualTo(TransactionType.TRANSFER_IN.name());
            softly.assertThat(transferIn.getAmount()).isEqualByComparingTo(amount);
            softly.assertThat(transferIn.getRelatedAccountId()).isEqualTo((long) senderAccountId);
        });
    }

    private void assertTransferNotSaved(BigDecimal expectedSenderBalance) {
        StepLogger.log("Проверить в БД, что перевода не было", () -> {
            softly.assertThat(DataBaseSteps.getAccountById(senderAccountId).getBalance())
                    .isEqualByComparingTo(expectedSenderBalance);
            softly.assertThat(DataBaseSteps.getTransactionsByAccountId(senderAccountId))
                    .extracting(TransactionDao::getType)
                    .containsOnly(TransactionType.DEPOSIT.name());

            softly.assertThat(DataBaseSteps.getAccountById(receiverAccountId).getBalance())
                    .isEqualByComparingTo(BigDecimal.ZERO);
            softly.assertThat(DataBaseSteps.getTransactionsByAccountId(receiverAccountId)).isEmpty();
        });
    }
}
