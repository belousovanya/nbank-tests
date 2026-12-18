package iteration2.ui;

import api.dao.AccountDao;
import api.dao.TransactionDao;
import api.dao.TransactionType;
import api.generators.RandomData;
import api.models.AccountResponse;
import api.requests.steps.DataBaseSteps;
import common.AccountLimits;
import common.BaseUiTest;
import common.annotations.Bug;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import ui.pages.BankAlert;
import ui.pages.DepositPage;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@UserSession
public class DepositTest extends BaseUiTest {
    private AccountResponse account;

    @BeforeEach
    public void createAccount() {
        account = SessionStorage.getSteps().createAccount();
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("validDepositAmounts")
    @Disabled("Баг фронтенда: страница депозита отправляет запрос в старом формате")
    @Bug("Страница /deposit отправляет в POST /accounts/deposit поля id, accountNumber, balance, "
            + "а бэкенд with_fraud_check_with_transfer_fix ждёт accountId и amount: депозит не проходит, "
            + "фронт показывает «Failed to deposit»")
    public void userCanDepositValidAmount(BigDecimal amount) {
        new DepositPage().open()
                .selectAccount(account.getId())
                .enterAmount(amount.toPlainString())
                .clickDeposit()
                .checkAlertMessageAndAccept(
                        BankAlert.DEPOSIT_SUCCESSFULLY.format(amount.toPlainString(), account.getAccountNumber()));

        assertThat(currentBalance()).isEqualByComparingTo(amount);

        assertDepositSaved(amount);
    }

    private static Stream<Arguments> validDepositAmounts() {
        return Stream.of(
                Arguments.of(Named.of("минимальная сумма", AccountLimits.MIN_AMOUNT)),
                Arguments.of(Named.of("случайная сумма", RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT))),
                Arguments.of(Named.of("максимальная сумма", AccountLimits.MAX_DEPOSIT))
        );
    }

    @Test
    public void userCannotDepositMoreThanMaxAmount() {
        BigDecimal amount = AccountLimits.MAX_DEPOSIT.add(AccountLimits.MIN_AMOUNT);

        new DepositPage().open()
                .selectAccount(account.getId())
                .enterAmount(amount.toPlainString())
                .clickDeposit()
                .checkAlertMessageAndAccept(BankAlert.DEPOSIT_MORE_THAN_MAX.getMessage());

        assertThat(currentBalance()).isEqualByComparingTo(BigDecimal.ZERO);

        assertAccountUnchanged();
    }

    @ParameterizedTest(name = "[{index}] Недопустимая сумма: ''{0}''")
    @ValueSource(strings = {"", "0", "-0.01"})
    public void userCannotDepositInvalidAmount(String amount) {
        new DepositPage().open()
                .selectAccount(account.getId())
                .enterAmount(amount)
                .clickDeposit()
                .checkAlertMessageAndAccept(BankAlert.PLEASE_ENTER_VALID_AMOUNT.getMessage());

        assertThat(currentBalance()).isEqualByComparingTo(BigDecimal.ZERO);

        assertAccountUnchanged();
    }

    @Test
    public void userCannotDepositWithoutSelectedAccount() {
        BigDecimal amount = RandomData.getAmount(AccountLimits.MIN_AMOUNT, AccountLimits.MAX_DEPOSIT);

        new DepositPage().open()
                .enterAmount(amount.toPlainString())
                .clickDeposit()
                .checkAlertMessageAndAccept(BankAlert.PLEASE_SELECT_AN_ACCOUNT.getMessage());

        assertThat(currentBalance()).isEqualByComparingTo(BigDecimal.ZERO);

        assertAccountUnchanged();
    }

    private BigDecimal currentBalance() {
        return SessionStorage.getSteps().getAccounts().getFirst().getBalance();
    }

    private void assertDepositSaved(BigDecimal amount) {
        AccountDao accountDao = DataBaseSteps.getAccountById(account.getId());
        assertThat(accountDao.getBalance()).isEqualByComparingTo(amount);

        List<TransactionDao> transactions = DataBaseSteps.getTransactionsByAccountId(account.getId());
        assertThat(transactions).hasSize(1);
        assertThat(transactions.getFirst().getType()).isEqualTo(TransactionType.DEPOSIT.name());
        assertThat(transactions.getFirst().getAmount()).isEqualByComparingTo(amount);
    }

    private void assertAccountUnchanged() {
        AccountDao accountDao = DataBaseSteps.getAccountById(account.getId());
        assertThat(accountDao.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(DataBaseSteps.getTransactionsByAccountId(account.getId())).isEmpty();
    }
}