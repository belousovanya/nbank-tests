package iteration2.ui;

import api.generators.RandomData;
import api.models.AccountResponse;
import api.requests.steps.UserSteps;
import common.AccountLimits;
import common.BaseUiTest;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.TransferPage;

import java.math.BigDecimal;
import java.math.RoundingMode;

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
        receiverName = RandomData.getName();
        receiver().changeName(receiverName);
    }

    @Test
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

        assertThat(balanceOf(sender())).isEqualByComparingTo(senderInitialBalance.subtract(amount));
        assertThat(balanceOf(receiver())).isEqualByComparingTo(amount);
    }

    @Test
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
    public void userCannotTransferWhenRecipientNameDoesNotMatch() {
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

    private void assertBalancesNotChanged() {
        assertThat(balanceOf(sender())).isEqualByComparingTo(senderInitialBalance);
        assertThat(balanceOf(receiver())).isEqualByComparingTo(BigDecimal.ZERO);
    }
}