package iteration1.ui;

import api.dao.AccountDao;
import api.dao.UserDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.models.AccountResponse;
import api.requests.steps.DataBaseSteps;
import common.BaseUiTest;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.UserDashboard;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateAccountTest extends BaseUiTest {
    @Test
    @UserSession
    public void userCanCreateAccountTest() {
        new UserDashboard().open()
                .createNewAccount()
                .checkAlertMessageAndAccept(BankAlert.NEW_ACCOUNT_CREATED.getMessage());

        List<AccountResponse> createdAccounts = SessionStorage.getSteps().getAccounts();

        assertThat(createdAccounts).hasSize(1);
        assertThat(createdAccounts.getFirst().getBalance()).isZero();

        UserDao userDao = DataBaseSteps.getUserByUsername(SessionStorage.getUser().getUsername());
        List<AccountDao> accountsInDb = DataBaseSteps.getAccountsByCustomerId(userDao.getId());
        assertThat(accountsInDb).hasSize(1);
        DaoAndModelAssertions.assertThat(createdAccounts.getFirst(), accountsInDb.getFirst()).match();
    }
}