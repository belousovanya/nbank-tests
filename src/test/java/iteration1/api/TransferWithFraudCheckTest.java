package iteration1.api;

import api.constants.FraudDecision;
import api.constants.TransferStatus;
import api.dao.TransactionDao;
import api.dao.TransactionType;
import api.generators.RandomData;
import api.models.CreateUserRequest;
import api.models.FraudCheckRequest;
import api.models.FraudCheckResponse;
import api.models.TransferWithFraudCheckResponse;
import api.models.comparison.ModelAssertions;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.requests.steps.UserSteps;
import common.AccountLimits;
import common.BaseTest;
import common.annotations.Bug;
import common.annotations.FraudCheckMock;
import common.mocks.FraudServiceBehavior;
import common.mocks.FraudServiceMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TransferWithFraudCheckTest extends BaseTest {
    private static final double FALLBACK_RISK_SCORE = 0.5;
    private static final String SERVICE_UNAVAILABLE = "Fraud detection service is currently unavailable";
    private static final String SERVER_ERROR = "Unexpected error during fraud check: 500 Server Error: [no body]";

    private UserSteps senderSteps;
    private int senderAccountId;
    private UserSteps receiverSteps;
    private int receiverAccountId;

    private BigDecimal initialBalance;
    private BigDecimal transferAmount;

    @BeforeEach
    public void prepareUsersAndAccounts() {
        CreateUserRequest sender = AdminSteps.createUser();
        senderSteps = new UserSteps(sender.getUsername(), sender.getPassword());
        senderAccountId = senderSteps.createAccount().getId();

        CreateUserRequest receiver = AdminSteps.createUser();
        receiverSteps = new UserSteps(receiver.getUsername(), receiver.getPassword());
        receiverAccountId = receiverSteps.createAccount().getId();

        initialBalance = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);
        transferAmount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, initialBalance);
        senderSteps.deposit(senderAccountId, initialBalance);
    }

    @Test
    @FraudCheckMock
    public void approvedTransferIsProcessedImmediately(FraudServiceMock fraudService) {
        TransferWithFraudCheckResponse response = transferWithFraudCheck();

        assertResponse(response, TransferStatus.APPROVED, fraudService.getResponse());
        assertMoneyTransferred();
        assertSentToFraudCheckOnce(fraudService, response);
    }

    @Test
    @FraudCheckMock(decision = FraudDecision.BLOCKED, riskScore = 0.9, reason = "High risk transaction")
    public void blockedTransferDoesNotMoveMoney(FraudServiceMock fraudService) {
        TransferWithFraudCheckResponse response = transferWithFraudCheck();

        assertResponse(response, TransferStatus.BLOCKED, fraudService.getResponse());
        assertMoneyNotMoved();
        assertSentToFraudCheckOnce(fraudService, response);
    }

    @Test
    @FraudCheckMock(decision = FraudDecision.REVIEW_REQUIRED, riskScore = 0.6, reason = "Suspicious transaction")
    public void transferGoesToManualReviewByDecision(FraudServiceMock fraudService) {
        checkTransferWaitsFor(TransferStatus.MANUAL_REVIEW_REQUIRED, fraudService);
    }

    @Test
    @FraudCheckMock(requiresManualReview = true)
    public void transferGoesToManualReviewByFlag(FraudServiceMock fraudService) {
        checkTransferWaitsFor(TransferStatus.MANUAL_REVIEW_REQUIRED, fraudService);
    }

    @Test
    @FraudCheckMock(decision = FraudDecision.VERIFICATION_REQUIRED, riskScore = 0.6, reason = "Unusual transaction")
    public void transferRequiresVerificationByDecision(FraudServiceMock fraudService) {
        checkTransferWaitsFor(TransferStatus.VERIFICATION_REQUIRED, fraudService);
    }

    @Test
    @Disabled("Баг бэкенда: перевод проходит, хотя Fraud Service требует доп. верификацию")
    @Bug("decision=APPROVED и additionalVerificationRequired=true: банк возвращает status=APPROVED и переводит деньги, "
            + "ожидаем VERIFICATION_REQUIRED")
    @FraudCheckMock(additionalVerificationRequired = true)
    public void transferRequiresVerificationByFlag(FraudServiceMock fraudService) {
        checkTransferWaitsFor(TransferStatus.VERIFICATION_REQUIRED, fraudService);
    }

    @Test
    @Disabled("Баг бэкенда: банк не прерывает ожидание ответа Fraud Service")
    @Bug("Fraud Service отвечает через 60 секунд: банк дожидается ответа и проводит перевод, "
            + "ожидаем fallback в MANUAL_REVIEW_REQUIRED")
    @FraudCheckMock(behavior = FraudServiceBehavior.TIMEOUT)
    public void transferGoesToManualReviewOnFraudServiceTimeout(FraudServiceMock fraudService) {
        checkFallbackToManualReview(fraudService, SERVICE_UNAVAILABLE);
    }

    @Test
    @FraudCheckMock(behavior = FraudServiceBehavior.CONNECTION_ERROR)
    public void transferGoesToManualReviewOnConnectionError(FraudServiceMock fraudService) {
        checkFallbackToManualReview(fraudService, SERVICE_UNAVAILABLE);
    }

    @Test
    @FraudCheckMock(behavior = FraudServiceBehavior.SERVER_ERROR)
    public void transferGoesToManualReviewOnServerError(FraudServiceMock fraudService) {
        checkFallbackToManualReview(fraudService, SERVER_ERROR);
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

        softly.assertThat(fraudService.getRequests()).isNotEmpty();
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

        softly.check(() -> ModelAssertions.assertThatModels(expected, response).match());
    }

    private void assertMoneyTransferred() {
        assertBalances(initialBalance.subtract(transferAmount), transferAmount);

        softly.assertThat(DataBaseSteps.getTransactionsByAccountId(receiverAccountId))
                .extracting(TransactionDao::getType)
                .containsExactly(TransactionType.TRANSFER_IN.name());
    }

    private void assertMoneyNotMoved() {
        assertBalances(initialBalance, BigDecimal.ZERO);

        softly.assertThat(DataBaseSteps.getTransactionsByAccountId(receiverAccountId)).isEmpty();
    }

    private void assertBalances(BigDecimal expectedSenderBalance, BigDecimal expectedReceiverBalance) {
        softly.assertThat(senderSteps.getAccounts().get(0).getBalance()).isEqualByComparingTo(expectedSenderBalance);
        softly.assertThat(receiverSteps.getAccounts().get(0).getBalance()).isEqualByComparingTo(expectedReceiverBalance);

        softly.assertThat(DataBaseSteps.getAccountById(senderAccountId).getBalance())
                .isEqualByComparingTo(expectedSenderBalance);
        softly.assertThat(DataBaseSteps.getAccountById(receiverAccountId).getBalance())
                .isEqualByComparingTo(expectedReceiverBalance);
    }

    private void assertSentToFraudCheckOnce(FraudServiceMock fraudService, TransferWithFraudCheckResponse response) {
        List<FraudCheckRequest> requests = fraudService.getRequests();
        assertThat(requests).hasSize(1);
        FraudCheckRequest request = requests.getFirst();
        softly.assertThat(request.getTransactionId()).isEqualTo(response.getTransactionId());
        softly.assertThat(request.getAccountId()).isEqualTo(senderAccountId);
        softly.assertThat(request.getRelatedAccountId()).isEqualTo(receiverAccountId);
        softly.assertThat(request.getAmount()).isEqualByComparingTo(transferAmount);
    }
}
