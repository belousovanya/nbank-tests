package iteration1.ui;

import api.models.AccountResponse;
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
    }
}