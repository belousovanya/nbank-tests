package iteration1.ui;

import api.dao.AccountDao;
import api.dao.UserDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.models.AccountResponse;
import api.requests.steps.DataBaseSteps;
import common.BaseUiTest;
import common.annotations.UserSession;
import common.helpers.StepLogger;
import common.storage.SessionStorage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.UserDashboard;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateAccountTest extends BaseUiTest {
    @Test
    @DisplayName("Пользователь может создать счёт")
    @UserSession
    public void userCanCreateAccountTest() {
        new UserDashboard().open()
                .createNewAccount()
                .checkAlertMessageAndAccept(BankAlert.NEW_ACCOUNT_CREATED.getMessage());

        List<AccountResponse> createdAccounts = SessionStorage.getSteps().getAccounts();

        StepLogger.log("Проверить, что у пользователя один счёт с нулевым балансом", () -> {
            assertThat(createdAccounts).hasSize(1);
            assertThat(createdAccounts.getFirst().getBalance()).isZero();
        });

        UserDao userDao = DataBaseSteps.getUserByUsername(SessionStorage.getUser().getUsername());
        List<AccountDao> accountsInDb = DataBaseSteps.getAccountsByCustomerId(userDao.getId());
        StepLogger.log("Проверить, что в БД один счёт пользователя", () -> {
            assertThat(accountsInDb).hasSize(1);
        });
        StepLogger.log("Сверить счёт из API с БД",
                () -> DaoAndModelAssertions.assertThat(createdAccounts.getFirst(), accountsInDb.getFirst()).match());
    }
}