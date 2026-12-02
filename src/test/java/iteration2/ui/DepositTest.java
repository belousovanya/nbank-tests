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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ui.pages.BankAlert;
import ui.pages.DepositPage;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

public class DepositTest extends BaseUiTest {
    private CreateUserRequest user;
    private AccountResponse account;
    private UserSteps userSteps;

    @BeforeEach
    public void prepareUserAndAccount() {
        user = AdminSteps.createUser();
        userSteps = new UserSteps(RequestSpecs.authAsUser(user.getUsername(), user.getPassword()));
        account = userSteps.createAccount();
    }

    @Test
    public void userCanDepositMoneyIntoAccount() {
        // ШАГ 1: логинимся под пользователем и открываем /deposit
        authAsUser(user);

        DepositPage depositPage = new DepositPage().open();

        // ШАГ 2: Выбираем созданный аккаунт и пополняем счет
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);

        depositPage.selectAccount(account.getId());
        depositPage.enterAmount(amount.toPlainString());
        depositPage.clickDeposit();

        // ШАГ 3: проверка алерта
        depositPage.checkAlertMessageAndAccept(
                BankAlert.DEPOSIT_SUCCESSFULLY.format(
                        amount.toPlainString(),
                        account.getAccountNumber()
                )
        );

        // ШАГ 4: проверка, что баланс изменился в API
        AccountResponse accountAfterDeposit = userSteps.getAccounts().get(0);
        assertThat(accountAfterDeposit.getBalance()).isEqualByComparingTo(amount);
    }

    @Test
    public void userCanDepositMaxAmount() {
        // ШАГ 1: логинимся под пользователем и открываем /deposit
        authAsUser(user);

        DepositPage depositPage = new DepositPage().open();

        // ШАГ 2: выбираем счёт и пополняем на максимальную сумму
        BigDecimal amount = AccountLimits.MAX_DEPOSIT;

        depositPage.selectAccount(account.getId());
        depositPage.enterAmount(amount.toPlainString());
        depositPage.clickDeposit();

        // ШАГ 3: проверка алерта
        depositPage.checkAlertMessageAndAccept(
                BankAlert.DEPOSIT_SUCCESSFULLY.format(
                        amount.toPlainString(),
                        account.getAccountNumber()
                )
        );

        // ШАГ 4: проверка, что баланс изменился в API
        AccountResponse accountAfterDeposit = userSteps.getAccounts().get(0);
        assertThat(accountAfterDeposit.getBalance()).isEqualByComparingTo(amount);
    }

    @Test
    public void userCannotDepositMoreThanMaxAmount() {
        // ШАГ 1: логинимся под пользователем и открываем /deposit
        authAsUser(user);

        DepositPage depositPage = new DepositPage().open();

        // ШАГ 2: выбираем счёт и пытаемся пополнить больше лимита
        BigDecimal amount = AccountLimits.MAX_DEPOSIT.add(AccountLimits.MIN_AMOUNT);

        depositPage.selectAccount(account.getId());
        depositPage.enterAmount(amount.toPlainString());
        depositPage.clickDeposit();

        // ШАГ 3: проверка алерта
        depositPage.checkAlertMessageAndAccept(
                BankAlert.DEPOSIT_MORE_THAN_MAX
                        .getMessage()
        );

        // ШАГ 4: проверка, что баланс не изменился в API
        AccountResponse accountAfterDeposit = userSteps.getAccounts().get(0);
        assertThat(accountAfterDeposit.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @ParameterizedTest(name = "[{index}] Недопустимая сумма: ''{0}''")
    @ValueSource(strings = {"", "0", "-0.01"})
    public void userCannotDepositInvalidAmount(String amount) {
        // ШАГ 1: логинимся под пользователем и открываем /deposit
        authAsUser(user);

        DepositPage depositPage = new DepositPage().open();

        // ШАГ 2: выбираем счёт и пытаемся пополнить баланс невалидными значениями
        depositPage.selectAccount(account.getId());
        depositPage.enterAmount(amount);
        depositPage.clickDeposit();

        // ШАГ 3: проверка алерта
        depositPage.checkAlertMessageAndAccept(
                BankAlert.PLEASE_ENTER_VALID_AMOUNT
                        .getMessage()
        );

        // ШАГ 4: проверка, что баланс не изменился в API
        AccountResponse accountAfterDeposit = userSteps.getAccounts().get(0);
        assertThat(accountAfterDeposit.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    public void userCannotDepositWithoutSelectedAccount() {
        // ШАГ 1: логинимся под пользователем и открываем /deposit
        authAsUser(user);

        DepositPage depositPage = new DepositPage().open();

        // ШАГ 2: Оставляем счёт пустым и пытаемся пополнить баланс
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);

        depositPage.enterAmount(amount.toPlainString());
        depositPage.clickDeposit();

        // ШАГ 3: проверка алерта
        depositPage.checkAlertMessageAndAccept(
                BankAlert.PLEASE_SELECT_AN_ACCOUNT
                        .getMessage()
        );

        // ШАГ 4: проверка, что баланс не изменился в API
        AccountResponse accountAfterDeposit = userSteps.getAccounts().get(0);
        assertThat(accountAfterDeposit.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
