package iteration2.ui;

import api.dao.TransactionDao;
import api.dao.TransactionType;
import api.generators.RandomData;
import api.models.AccountResponse;
import api.requests.steps.DataBaseSteps;
import api.requests.steps.UserSteps;
import common.AccountLimits;
import common.BaseUiTest;
import common.annotations.Bug;
import common.annotations.UserSession;
import common.helpers.StepLogger;
import common.storage.SessionStorage;
import io.qameta.allure.Issue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.TransferPage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@UserSession(2)
public class TransferMoneyTest extends BaseUiTest {
    private AccountResponse senderAccount;
    private BigDecimal senderInitialBalance;

    private AccountResponse receiverAccount;
    private String receiverName;

    // выполняется ПОСЛЕ UserSessionExtension: оба пользователя уже созданы, отправитель залогинен
    @BeforeEach
    public void prepareAccounts() {
        senderAccount = sender().createAccount();
        senderInitialBalance = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);
        sender().deposit(senderAccount.getId(), senderInitialBalance);

        receiverAccount = receiver().createAccount();

        // Имя получателю не сохраняем: из-за бага бэкенда оно всё равно не сохраняется,
        // а фронт сверяет имя, только если оно есть у получателя.
        // Сверку имени проверяет userCannotTransferWhenRecipientNameDoesNotMatch
        receiverName = RandomData.getName();
    }

    @Test
    @DisplayName("Пользователь может перевести деньги на счёт другого пользователя")
    public void userCanTransferValidAmountToAnotherUsersAccount() {
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);

        new TransferPage().open()
                .selectSenderAccount(senderAccount.getId())
                .enterRecipientName(receiverName)
                .enterRecipientAccountNumber(receiverAccount.getAccountNumber())
                .enterAmount(amount.toPlainString())
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(
                        BankAlert.TRANSFER_SUCCESSFULLY.format(amount.toPlainString(), receiverAccount.getAccountNumber()));

        StepLogger.log("Проверить балансы через API", () -> {
            assertThat(balanceOf(sender())).isEqualByComparingTo(senderInitialBalance.subtract(amount));
            assertThat(balanceOf(receiver())).isEqualByComparingTo(amount);
        });

        assertTransferSaved(amount);
    }

    @Test
    @DisplayName("Пользователь не может перевести больше, чем есть на счёте")
    public void userCannotTransferMoreThanBalance() {
        BigDecimal amount = senderInitialBalance.add(AccountLimits.MIN_AMOUNT);

        new TransferPage().open()
                .selectSenderAccount(senderAccount.getId())
                .enterRecipientName(receiverName)
                .enterRecipientAccountNumber(receiverAccount.getAccountNumber())
                .enterAmount(amount.toPlainString())
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_INSUFFICIENT_FUNDS.getMessage());

        assertBalancesNotChanged();
    }

    @Test
    @DisplayName("Пользователь не может перевести деньги без подтверждения")
    public void userCannotTransferWithoutConfirmation() {
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);

        new TransferPage().open()
                .selectSenderAccount(senderAccount.getId())
                .enterRecipientName(receiverName)
                .enterRecipientAccountNumber(receiverAccount.getAccountNumber())
                .enterAmount(amount.toPlainString())
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.PLEASE_FILL_ALL_FIELDS_AND_CONFIRM.getMessage());

        assertBalancesNotChanged();
    }

    @Test
    @DisplayName("Пользователь не может перевести деньги на несуществующий счёт")
    public void userCannotTransferToNonexistentAccount() {
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);
        String nonexistentAccountNumber = "ACC999999999";

        new TransferPage().open()
                .selectSenderAccount(senderAccount.getId())
                .enterRecipientName(receiverName)
                .enterRecipientAccountNumber(nonexistentAccountNumber)
                .enterAmount(amount.toPlainString())
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.USER_NOT_FOUND_BY_ACCOUNT.getMessage());

        assertBalancesNotChanged();
    }

    @Test
    @DisplayName("Пользователь не может перевести деньги, если имя получателя не совпадает")
    // Баг-трекер: https://github.com/belousovanya/nbank-tests/issues/33
    @Issue("33")
    @Disabled("Баг бэкенда: новое имя не сохраняется (образ with_fraud_check_with_transfer_fix)")
    @Bug("Получателю нельзя задать имя: GET /customer/profile после PUT отдаёт name = null, "
            + "поэтому фронт не сверяет имя получателя")
    public void userCannotTransferWhenRecipientNameDoesNotMatch() {
        receiver().changeName(receiverName);

        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);
        String wrongRecipientName = RandomData.getName();

        new TransferPage().open()
                .selectSenderAccount(senderAccount.getId())
                .enterRecipientName(wrongRecipientName)
                .enterRecipientAccountNumber(receiverAccount.getAccountNumber())
                .enterAmount(amount.toPlainString())
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.RECIPIENT_NAME_DOES_NOT_MATCH.getMessage());

        assertBalancesNotChanged();
    }

    @Test
    @DisplayName("Пользователь не может перевести деньги, не выбрав счёт")
    public void userCannotTransferWithoutSelectedAccount() {
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);

        new TransferPage().open()
                .enterRecipientName(receiverName)
                .enterRecipientAccountNumber(receiverAccount.getAccountNumber())
                .enterAmount(amount.toPlainString())
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.PLEASE_FILL_ALL_FIELDS_AND_CONFIRM.getMessage());

        assertBalancesNotChanged();
    }

    @Test
    @DisplayName("Пользователь не может перевести деньги без счёта получателя")
    public void userCannotTransferWithEmptyRecipientAccount() {
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);

        new TransferPage().open()
                .selectSenderAccount(senderAccount.getId())
                .enterRecipientName(receiverName)
                .enterAmount(amount.toPlainString())
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.PLEASE_FILL_ALL_FIELDS_AND_CONFIRM.getMessage());

        assertBalancesNotChanged();
    }

    @Test
    @DisplayName("Пользователь не может перевести деньги без суммы")
    public void userCannotTransferWithEmptyAmount() {
        new TransferPage().open()
                .selectSenderAccount(senderAccount.getId())
                .enterRecipientName(receiverName)
                .enterRecipientAccountNumber(receiverAccount.getAccountNumber())
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.PLEASE_FILL_ALL_FIELDS_AND_CONFIRM.getMessage());

        assertBalancesNotChanged();
    }

    private UserSteps sender() {
        return SessionStorage.getSteps(1);
    }

    private UserSteps receiver() {
        return SessionStorage.getSteps(2);
    }

    private BigDecimal balanceOf(UserSteps steps) {
        return steps.getAccounts().getFirst().getBalance().setScale(AccountLimits.MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private void assertTransferSaved(BigDecimal amount) {
        StepLogger.log("Проверить, что перевод сохранился в БД", () -> {
            assertThat(DataBaseSteps.getAccountById(senderAccount.getId()).getBalance())
                    .isEqualByComparingTo(senderInitialBalance.subtract(amount));
            assertThat(DataBaseSteps.getAccountById(receiverAccount.getId()).getBalance())
                    .isEqualByComparingTo(amount);

            TransactionDao transferOut = DataBaseSteps.getTransactionsByAccountId(senderAccount.getId()).getLast();
            assertThat(transferOut.getType()).isEqualTo(TransactionType.TRANSFER_OUT.name());
            assertThat(transferOut.getAmount()).isEqualByComparingTo(amount);
            assertThat(transferOut.getRelatedAccountId()).isEqualTo((long) receiverAccount.getId());

            List<TransactionDao> receiverTransactions = DataBaseSteps.getTransactionsByAccountId(receiverAccount.getId());
            assertThat(receiverTransactions).hasSize(1);
            TransactionDao transferIn = receiverTransactions.getFirst();
            assertThat(transferIn.getType()).isEqualTo(TransactionType.TRANSFER_IN.name());
            assertThat(transferIn.getAmount()).isEqualByComparingTo(amount);
            assertThat(transferIn.getRelatedAccountId()).isEqualTo((long) senderAccount.getId());
        });
    }

    private void assertBalancesNotChanged() {
        StepLogger.log("Проверить через API, что балансы не изменились", () -> {
            assertThat(balanceOf(sender())).isEqualByComparingTo(senderInitialBalance);
            assertThat(balanceOf(receiver())).isEqualByComparingTo(BigDecimal.ZERO);
        });

        StepLogger.log("Проверить в БД, что перевода не было", () -> {
            assertThat(DataBaseSteps.getAccountById(senderAccount.getId()).getBalance())
                    .isEqualByComparingTo(senderInitialBalance);
            assertThat(DataBaseSteps.getTransactionsByAccountId(senderAccount.getId()))
                    .extracting(TransactionDao::getType)
                    .containsOnly(TransactionType.DEPOSIT.name());

            assertThat(DataBaseSteps.getAccountById(receiverAccount.getId()).getBalance())
                    .isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(DataBaseSteps.getTransactionsByAccountId(receiverAccount.getId())).isEmpty();
        });
    }
}