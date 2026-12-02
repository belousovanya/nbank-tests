package iteration2.ui;

import api.generators.RandomData;
import api.models.AccountResponse;
import api.models.CreateUserRequest;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import common.AccountLimits;
import common.BaseUiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.TransferPage;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.assertj.core.api.Assertions.assertThat;

public class TransferMoneyTest extends BaseUiTest {
    private CreateUserRequest senderUser;
    private UserSteps senderSteps;
    private AccountResponse senderAccount;
    private BigDecimal senderInitialBalance;

    private UserSteps receiverSteps;
    private AccountResponse receiverAccount;
    private String receiverName;

    @BeforeEach
    public void prepareUserAndAccount() {
        senderUser = AdminSteps.createUser();
        senderSteps = new UserSteps(RequestSpecs.authAsUser(senderUser.getUsername(), senderUser.getPassword()));
        senderAccount = senderSteps.createAccount();

        senderInitialBalance = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);
        senderSteps.deposit(senderAccount.getId(), senderInitialBalance);

        CreateUserRequest receiverUser = AdminSteps.createUser();
        receiverSteps = new UserSteps(RequestSpecs.authAsUser(receiverUser.getUsername(), receiverUser.getPassword()));
        receiverAccount = receiverSteps.createAccount();

        receiverName = RandomData.getName();
        receiverSteps.changeName(receiverName);
    }

    @Test
    public void userCanTransferValidAmountToAnotherUsersAccount() {
        // ШАГ 1: логинимся под отправителем и открываем /transfer
        authAsUser(senderUser);

        TransferPage transferPage = new TransferPage().open();

        // ШАГ 2: заполняем форму и отправляем перевод
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);

        transferPage.selectSenderAccount(senderAccount.getId());
        transferPage.enterRecipientName(receiverName);
        transferPage.enterRecipientAccountNumber(receiverAccount.getAccountNumber());
        transferPage.enterAmount(amount.toPlainString());
        transferPage.confirmTransfer();
        transferPage.sendTransfer();

        // ШАГ 3: проверка алерта
        transferPage.checkAlertMessageAndAccept(
                BankAlert.TRANSFER_SUCCESSFULLY.format(
                        amount.toPlainString(),
                        receiverAccount.getAccountNumber()
                )
        );

        // ШАГ 4: проверка через API: у отправителя списалось, получателю пришло
        assertThat(balanceOf(senderSteps)).isEqualByComparingTo(senderInitialBalance.subtract(amount));
        assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(amount);
    }

    @Test
    public void userCannotTransferMoreThanBalance() {
        // ШАГ 1: логинимся под отправителем и открываем /transfer
        authAsUser(senderUser);

        TransferPage transferPage = new TransferPage().open();

        // ШАГ 2: пытаемся перевести на копейку больше, чем лежит на счёте (проверку делает бэкенд)
        BigDecimal amount = senderInitialBalance.add(AccountLimits.MIN_AMOUNT);

        transferPage.selectSenderAccount(senderAccount.getId());
        transferPage.enterRecipientName(receiverName);
        transferPage.enterRecipientAccountNumber(receiverAccount.getAccountNumber());
        transferPage.enterAmount(amount.toPlainString());
        transferPage.confirmTransfer();
        transferPage.sendTransfer();

        // ШАГ 3: проверка алерта: фронт показал ошибку, которую вернул бэкенд
        transferPage.checkAlertMessageAndAccept(
                BankAlert.TRANSFER_INSUFFICIENT_FUNDS
                        .getMessage()
        );

        // ШАГ 4: проверка через API, что балансы не изменились
        assertThat(balanceOf(senderSteps)).isEqualByComparingTo(senderInitialBalance);
        assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    public void userCannotTransferWithoutConfirmation() {
        // ШАГ 1: логинимся под отправителем и открываем /transfer
        authAsUser(senderUser);

        TransferPage transferPage = new TransferPage().open();

        // ШАГ 2: заполняем все поля, но НЕ ставим галочку подтверждения
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);

        transferPage.selectSenderAccount(senderAccount.getId());
        transferPage.enterRecipientName(receiverName);
        transferPage.enterRecipientAccountNumber(receiverAccount.getAccountNumber());
        transferPage.enterAmount(amount.toPlainString());
        transferPage.sendTransfer();

        // ШАГ 3: проверка алерта
        transferPage.checkAlertMessageAndAccept(
                BankAlert.PLEASE_FILL_ALL_FIELDS_AND_CONFIRM
                        .getMessage()
        );

        // ШАГ 4: проверка через API, что балансы не изменились
        assertThat(balanceOf(senderSteps)).isEqualByComparingTo(senderInitialBalance);
        assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    public void userCannotTransferToNonexistentAccount() {
        // ШАГ 1: логинимся под отправителем и открываем /transfer
        authAsUser(senderUser);

        TransferPage transferPage = new TransferPage().open();

        // ШАГ 2: вводим номер счёта, которого нет в банке
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);
        String nonexistentAccountNumber = "ACC999999999";

        transferPage.selectSenderAccount(senderAccount.getId());
        transferPage.enterRecipientName(receiverName);
        transferPage.enterRecipientAccountNumber(nonexistentAccountNumber);
        transferPage.enterAmount(amount.toPlainString());
        transferPage.confirmTransfer();
        transferPage.sendTransfer();

        // ШАГ 3: проверка алерта
        transferPage.checkAlertMessageAndAccept(
                BankAlert.USER_NOT_FOUND_BY_ACCOUNT
                        .getMessage()
        );

        // ШАГ 4: проверка через API, что балансы не изменились
        assertThat(balanceOf(senderSteps)).isEqualByComparingTo(senderInitialBalance);
        assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    public void userCannotTransferWhenRecipientNameDoesNotMatch() {
        // ШАГ 1: логинимся под отправителем и открываем /transfer
        authAsUser(senderUser);

        TransferPage transferPage = new TransferPage().open();

        // ШАГ 2: вводим чужое имя получателя
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);
        String wrongRecipientName = RandomData.getName();

        transferPage.selectSenderAccount(senderAccount.getId());
        transferPage.enterRecipientName(wrongRecipientName);
        transferPage.enterRecipientAccountNumber(receiverAccount.getAccountNumber());
        transferPage.enterAmount(amount.toPlainString());
        transferPage.confirmTransfer();
        transferPage.sendTransfer();

        // ШАГ 3: проверка алерта
        transferPage.checkAlertMessageAndAccept(
                BankAlert.RECIPIENT_NAME_DOES_NOT_MATCH
                        .getMessage()
        );

        // ШАГ 4: проверка через API, что балансы не изменились
        assertThat(balanceOf(senderSteps)).isEqualByComparingTo(senderInitialBalance);
        assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
    }


    @Test
    public void userCannotTransferWithoutSelectedAccount() {
        // ШАГ 1: логинимся под отправителем и открываем /transfer
        authAsUser(senderUser);

        TransferPage transferPage = new TransferPage().open();

        // ШАГ 2: заполняем всё, кроме счёта отправителя (в списке остаётся -- Choose an account --)
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);

        transferPage.enterRecipientName(receiverName);
        transferPage.enterRecipientAccountNumber(receiverAccount.getAccountNumber());
        transferPage.enterAmount(amount.toPlainString());
        transferPage.confirmTransfer();
        transferPage.sendTransfer();

        // ШАГ 3: проверка алерта
        transferPage.checkAlertMessageAndAccept(
                BankAlert.PLEASE_FILL_ALL_FIELDS_AND_CONFIRM
                        .getMessage()
        );

        // ШАГ 4: проверка через API, что балансы не изменились
        assertThat(balanceOf(senderSteps)).isEqualByComparingTo(senderInitialBalance);
        assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    public void userCannotTransferWithEmptyRecipientAccount() {
        // ШАГ 1: логинимся под отправителем и открываем /transfer
        authAsUser(senderUser);

        TransferPage transferPage = new TransferPage().open();

        // ШАГ 2: заполняем всё, кроме номера счёта получателя
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, senderInitialBalance);

        transferPage.selectSenderAccount(senderAccount.getId());
        transferPage.enterRecipientName(receiverName);
        transferPage.enterAmount(amount.toPlainString());
        transferPage.confirmTransfer();
        transferPage.sendTransfer();

        // ШАГ 3: проверка алерта
        transferPage.checkAlertMessageAndAccept(
                BankAlert.PLEASE_FILL_ALL_FIELDS_AND_CONFIRM
                        .getMessage()
        );


        // ШАГ 4: проверка через API, что балансы не изменились
        assertThat(balanceOf(senderSteps)).isEqualByComparingTo(senderInitialBalance);
        assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    public void userCannotTransferWithEmptyAmount() {
        // ШАГ 1: логинимся под отправителем и открываем /transfer
        authAsUser(senderUser);

        TransferPage transferPage = new TransferPage().open();

        // ШАГ 2: заполняем всё, кроме суммы
        transferPage.selectSenderAccount(senderAccount.getId());
        transferPage.enterRecipientName(receiverName);
        transferPage.enterRecipientAccountNumber(receiverAccount.getAccountNumber());
        transferPage.confirmTransfer();
        transferPage.sendTransfer();

        // ШАГ 3: проверка алерта
        transferPage.checkAlertMessageAndAccept(
                BankAlert.PLEASE_FILL_ALL_FIELDS_AND_CONFIRM
                        .getMessage()
        );

        // ШАГ 4: проверка через API, что балансы не изменились
        assertThat(balanceOf(senderSteps)).isEqualByComparingTo(senderInitialBalance);
        assertThat(balanceOf(receiverSteps)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    private BigDecimal balanceOf(UserSteps steps) {
        return steps.getAccounts().get(0).getBalance().setScale(AccountLimits.MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
