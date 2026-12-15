package iteration1.api;

import api.generators.RandomData;
import api.models.CreateUserRequest;
import api.models.TransferResponse;
import api.models.comparison.ModelAssertions;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import common.AccountLimits;
import common.BaseTest;
import common.annotations.FraudCheckMock;
import common.extensions.FraudCheckWireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;

@ExtendWith(FraudCheckWireMockExtension.class)
public class TransferWithFraudCheckTest extends BaseTest {

    @Test
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "APPROVED",
            riskScore = 0.2,
            reason = "Low risk transaction",
            requiresManualReview = false,
            additionalVerificationRequired = false
    )
    public void testTransferWithFraudCheck() {
        // подготовка: отправитель со счётом и деньгами
        CreateUserRequest user1 = AdminSteps.createUser();
        UserSteps userSteps1 = new UserSteps(user1.getUsername(), user1.getPassword());
        int account1Id = userSteps1.createAccount().getId();

        BigDecimal depositAmount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);
        userSteps1.deposit(account1Id, depositAmount);

        // подготовка: получатель с пустым счётом
        CreateUserRequest user2 = AdminSteps.createUser();
        UserSteps userSteps2 = new UserSteps(user2.getUsername(), user2.getPassword());
        int account2Id = userSteps2.createAccount().getId();

        // действие: перевод не больше депозита
        BigDecimal transferAmount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, depositAmount);
        TransferResponse transferResponse = userSteps1.transferWithFraudCheck(account1Id, account2Id, transferAmount);

        // проверка: банк правильно обработал решение APPROVED
        TransferResponse expectedResponse = TransferResponse.builder()
                .status("APPROVED")
                .message("Transfer approved and processed immediately")
                .amount(transferAmount)
                .senderAccountId(account1Id)
                .receiverAccountId(account2Id)
                .fraudRiskScore(0.2)
                .fraudReason("Low risk transaction")
                .requiresManualReview(false)
                .requiresVerification(false)
                .build();

        softly.assertThat(transferResponse).isNotNull();
        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }
}
