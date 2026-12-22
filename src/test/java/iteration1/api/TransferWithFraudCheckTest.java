package iteration1.api;

import api.constants.FraudDecision;
import api.constants.TransferStatus;
import api.dao.TransactionDao;
import api.dao.TransactionType;
import api.generators.RandomData;
import api.models.CreateUserRequest;
import api.models.FraudCheckRequest;
import api.models.FraudCheckResponse;
import api.models.TransferRequest;
import api.models.TransferWithFraudCheckResponse;
import api.models.comparison.ModelAssertions;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.AccountLimits;
import common.BaseTest;
import common.annotations.Bug;
import common.annotations.FraudCheckMock;
import common.helpers.StepLogger;
import common.mocks.FraudServiceBehavior;
import common.mocks.FraudServiceMock;
import io.qameta.allure.Issue;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TransferWithFraudCheckTest extends BaseTest {
    private static final double FALLBACK_RISK_SCORE = 0.5;
    private static final String SERVICE_UNAVAILABLE = "Fraud detection service is currently unavailable";
    private static final String SERVER_ERROR = "Unexpected error during fraud check: 500 Server Error: [no body]";

    private RequestSpecification senderSpec;
    private UserSteps senderSteps;
    private int senderAccountId;
    private RequestSpecification receiverSpec;
    private UserSteps receiverSteps;
    private int receiverAccountId;

    private BigDecimal initialBalance;
    private BigDecimal transferAmount;

    @BeforeEach
    public void prepareUsersAndAccounts() {
        CreateUserRequest sender = AdminSteps.createUser();
        senderSpec = RequestSpecs.authAsUser(sender.getUsername(), sender.getPassword());
        senderSteps = new UserSteps(senderSpec);
        senderAccountId = senderSteps.createAccount().getId();

        CreateUserRequest receiver = AdminSteps.createUser();
        receiverSpec = RequestSpecs.authAsUser(receiver.getUsername(), receiver.getPassword());
        receiverSteps = new UserSteps(receiverSpec);
        receiverAccountId = receiverSteps.createAccount().getId();

        initialBalance = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);
        transferAmount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, initialBalance);
        senderSteps.deposit(senderAccountId, initialBalance);
    }

    @Test
    @DisplayName("Одобренный перевод проходит сразу")
    @FraudCheckMock
    public void approvedTransferIsProcessedImmediately(FraudServiceMock fraudService) {
        TransferWithFraudCheckResponse response = transferWithFraudCheck();

        assertResponse(response, TransferStatus.APPROVED, fraudService.getResponse());
        assertMoneyTransferred();
        assertSentToFraudCheckOnce(fraudService, response);
    }

    @Test
    @DisplayName("При заблокированном переводе деньги не списываются")
    @FraudCheckMock(decision = FraudDecision.BLOCKED, riskScore = 0.9, reason = "High risk transaction")
    public void blockedTransferDoesNotMoveMoney(FraudServiceMock fraudService) {
        TransferWithFraudCheckResponse response = transferWithFraudCheck();

        assertResponse(response, TransferStatus.BLOCKED, fraudService.getResponse());
        assertMoneyNotMoved();
        assertSentToFraudCheckOnce(fraudService, response);
    }

    @Test
    @DisplayName("Перевод уходит на ручную проверку по решению Fraud Service")
    @FraudCheckMock(decision = FraudDecision.REVIEW_REQUIRED, riskScore = 0.6, reason = "Suspicious transaction")
    public void transferGoesToManualReviewByDecision(FraudServiceMock fraudService) {
        checkTransferWaitsFor(TransferStatus.MANUAL_REVIEW_REQUIRED, fraudService);
    }

    @Test
    @DisplayName("Перевод уходит на ручную проверку по флагу requiresManualReview")
    @FraudCheckMock(requiresManualReview = true)
    public void transferGoesToManualReviewByFlag(FraudServiceMock fraudService) {
        checkTransferWaitsFor(TransferStatus.MANUAL_REVIEW_REQUIRED, fraudService);
    }

    @Test
    @DisplayName("Перевод требует верификации по решению Fraud Service")
    @FraudCheckMock(decision = FraudDecision.VERIFICATION_REQUIRED, riskScore = 0.6, reason = "Unusual transaction")
    public void transferRequiresVerificationByDecision(FraudServiceMock fraudService) {
        checkTransferWaitsFor(TransferStatus.VERIFICATION_REQUIRED, fraudService);
    }

    @Test
    @DisplayName("Перевод требует верификации по флагу additionalVerificationRequired")
    // Баг-трекер: https://github.com/belousovanya/nbank-tests/issues/36
    @Issue("36")
    @Disabled("Баг бэкенда: перевод проходит, хотя Fraud Service требует доп. верификацию")
    @Bug("decision=APPROVED и additionalVerificationRequired=true: банк возвращает status=APPROVED и переводит деньги, "
            + "ожидаем VERIFICATION_REQUIRED")
    @FraudCheckMock(additionalVerificationRequired = true)
    public void transferRequiresVerificationByFlag(FraudServiceMock fraudService) {
        checkTransferWaitsFor(TransferStatus.VERIFICATION_REQUIRED, fraudService);
    }

    @Test
    @DisplayName("Перевод уходит на ручную проверку, если Fraud Service долго не отвечает")
    // Баг-трекер: https://github.com/belousovanya/nbank-tests/issues/37
    @Issue("37")
    @Disabled("Баг бэкенда: банк не прерывает ожидание ответа Fraud Service")
    @Bug("Fraud Service отвечает через 60 секунд: банк дожидается ответа и проводит перевод, "
            + "ожидаем fallback в MANUAL_REVIEW_REQUIRED")
    @FraudCheckMock(behavior = FraudServiceBehavior.TIMEOUT)
    public void transferGoesToManualReviewOnFraudServiceTimeout(FraudServiceMock fraudService) {
        checkFallbackToManualReview(fraudService, SERVICE_UNAVAILABLE);
    }

    @Test
    @DisplayName("Перевод уходит на ручную проверку, если Fraud Service недоступен")
    @FraudCheckMock(behavior = FraudServiceBehavior.CONNECTION_ERROR)
    public void transferGoesToManualReviewOnConnectionError(FraudServiceMock fraudService) {
        checkFallbackToManualReview(fraudService, SERVICE_UNAVAILABLE);
    }

    @Test
    @DisplayName("Перевод уходит на ручную проверку, если Fraud Service вернул ошибку 500")
    @FraudCheckMock(behavior = FraudServiceBehavior.SERVER_ERROR)
    public void transferGoesToManualReviewOnServerError(FraudServiceMock fraudService) {
        checkFallbackToManualReview(fraudService, SERVER_ERROR);
    }

    @Test
    @DisplayName("Нельзя перевести с проверкой на мошенничество больше, чем есть на счёте")
    public void userCannotTransferMoreThanAvailableBalance() {
        checkTransferIsRejected(senderSpec, initialBalance.add(AccountLimits.MIN_AMOUNT),
                ResponseSpecs.requestReturnsBadRequest());
    }

    @Test
    @DisplayName("Нельзя перевести с проверкой на мошенничество деньги с чужого счёта")
    public void userCannotTransferFromAnotherUsersAccount() {
        checkTransferIsRejected(receiverSpec, transferAmount, ResponseSpecs.requestReturnsForbidden());
    }

    private void checkTransferIsRejected(RequestSpecification userSpec, BigDecimal amount, ResponseSpecification expected) {
        TransferRequest request = TransferRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverAccountId)
                .amount(amount)
                .build();

        new CrudRequester(userSpec, Endpoint.TRANSFER_WITH_FRAUD_CHECK, expected).post(request);

        assertMoneyNotMoved();
    }

    private TransferWithFraudCheckResponse transferWithFraudCheck() {
        return senderSteps.transferWithFraudCheck(senderAccountId, receiverAccountId, transferAmount);
    }

    private void checkTransferWaitsFor(TransferStatus status, FraudServiceMock fraudService) {
        TransferWithFraudCheckResponse response = transferWithFraudCheck();

        assertResponse(response, status, fraudService.getResponse());
        assertMoneyNotMoved();
        assertSentToFraudCheckOnce(fraudService, response);
    }

    private void checkFallbackToManualReview(FraudServiceMock fraudService, String expectedReason) {
        TransferWithFraudCheckResponse response = transferWithFraudCheck();

        FraudCheckResponse fallback = FraudCheckResponse.builder()
                .riskScore(FALLBACK_RISK_SCORE)
                .reason(expectedReason)
                .requiresManualReview(true)
                .build();
        assertResponse(response, TransferStatus.MANUAL_REVIEW_REQUIRED, fallback);
        assertMoneyNotMoved();

        StepLogger.log("Проверить, что банк обращался в Fraud Service", () -> {
            softly.assertThat(fraudService.getRequests()).isNotEmpty();
        });
    }

    private void assertResponse(TransferWithFraudCheckResponse response, TransferStatus status, FraudCheckResponse fraud) {
        TransferWithFraudCheckResponse expected = TransferWithFraudCheckResponse.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverAccountId)
                .amount(transferAmount)
                .status(status.name())
                .message(status.getMessage())
                .fraudRiskScore(fraud.getRiskScore())
                .fraudReason(fraud.getReason())
                .requiresManualReview(fraud.isRequiresManualReview())
                .requiresVerification(fraud.isAdditionalVerificationRequired())
                .build();

        softly.check(() -> StepLogger.log("Сверить ответ на перевод с ожидаемым",
                () -> ModelAssertions.assertThatModels(expected, response).match()));
    }

    private void assertMoneyTransferred() {
        assertBalances(initialBalance.subtract(transferAmount), transferAmount);

        StepLogger.log("Проверить, что у получателя в БД одно зачисление", () -> {
            softly.assertThat(DataBaseSteps.getTransactionsByAccountId(receiverAccountId))
                    .extracting(TransactionDao::getType)
                    .containsExactly(TransactionType.TRANSFER_IN.name());
        });
    }

    private void assertMoneyNotMoved() {
        assertBalances(initialBalance, BigDecimal.ZERO);

        StepLogger.log("Проверить, что у получателя в БД нет транзакций", () -> {
            softly.assertThat(DataBaseSteps.getTransactionsByAccountId(receiverAccountId)).isEmpty();
        });
    }

    private void assertBalances(BigDecimal expectedSenderBalance, BigDecimal expectedReceiverBalance) {
        StepLogger.log("Проверить балансы через API", () -> {
            softly.assertThat(senderSteps.getAccounts().get(0).getBalance()).isEqualByComparingTo(expectedSenderBalance);
            softly.assertThat(receiverSteps.getAccounts().get(0).getBalance()).isEqualByComparingTo(expectedReceiverBalance);
        });

        StepLogger.log("Проверить балансы в БД", () -> {
            softly.assertThat(DataBaseSteps.getAccountById(senderAccountId).getBalance())
                    .isEqualByComparingTo(expectedSenderBalance);
            softly.assertThat(DataBaseSteps.getAccountById(receiverAccountId).getBalance())
                    .isEqualByComparingTo(expectedReceiverBalance);
        });
    }

    private void assertSentToFraudCheckOnce(FraudServiceMock fraudService, TransferWithFraudCheckResponse response) {
        StepLogger.log("Проверить, что банк отправил в Fraud Service один запрос", () -> {
            List<FraudCheckRequest> requests = fraudService.getRequests();
            assertThat(requests).hasSize(1);
            FraudCheckRequest request = requests.getFirst();
            softly.assertThat(request.getTransactionId()).isEqualTo(response.getTransactionId());
            softly.assertThat(request.getAccountId()).isEqualTo(senderAccountId);
            softly.assertThat(request.getRelatedAccountId()).isEqualTo(receiverAccountId);
            softly.assertThat(request.getAmount()).isEqualByComparingTo(transferAmount);
        });
    }
}
