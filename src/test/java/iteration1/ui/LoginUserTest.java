package iteration1.ui;

import api.dao.UserDao;
import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.UserRole;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import com.codeborne.selenide.Condition;
import common.BaseUiTest;
import org.junit.jupiter.api.Test;
import ui.pages.AdminPanel;
import ui.pages.BankAlert;
import ui.pages.LoginPage;
import ui.pages.UserDashboard;

import static org.assertj.core.api.Assertions.assertThat;

public class LoginUserTest extends BaseUiTest {
    @Test
    public void adminCanLoginWithCorrectDataTest() {
        CreateUserRequest admin = CreateUserRequest.getAdmin();

        new LoginPage().open().login(admin.getUsername(), admin.getPassword())
                .getPage(AdminPanel.class).getAdminPanelText().shouldBe(Condition.visible);

        UserDao adminDao = DataBaseSteps.getUserByUsername(admin.getUsername());
        assertThat(adminDao.getRole()).isEqualTo(UserRole.ADMIN.name());
    }

    @Test
    public void userCanLoginWithCorrectDataTest() {
        CreateUserRequest user = AdminSteps.createUser();

        new LoginPage().open().login(user.getUsername(), user.getPassword())
                .getPage(UserDashboard.class).getWelcomeText()
                .shouldBe(Condition.visible).shouldHave(Condition.text("Welcome, noname!"));

        UserDao userDao = DataBaseSteps.getUserByUsername(user.getUsername());
        assertThat(userDao.getRole()).isEqualTo(UserRole.USER.name());
        assertThat(userDao.getName()).isNull();
    }

    @Test
    public void userCannotLoginWithWrongPasswordTest() {
        CreateUserRequest user = AdminSteps.createUser();
        String wrongPassword = RandomModelGenerator.generate(CreateUserRequest.class).getPassword();

        new LoginPage().open().login(user.getUsername(), wrongPassword)
                .checkAlertMessageAndAccept(BankAlert.INVALID_CREDENTIALS.getMessage())
                .checkUserIsNotLoggedIn();
    }
}
