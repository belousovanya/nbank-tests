package iteration1.ui;

import api.dao.UserDao;
import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.UserRole;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import com.codeborne.selenide.Condition;
import common.BaseUiTest;
import common.helpers.StepLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ui.pages.AdminPanel;
import ui.pages.BankAlert;
import ui.pages.LoginPage;
import ui.pages.UserDashboard;

import static org.assertj.core.api.Assertions.assertThat;

public class LoginUserTest extends BaseUiTest {
    @Test
    @DisplayName("Админ может войти с верными данными")
    public void adminCanLoginWithCorrectDataTest() {
        CreateUserRequest admin = CreateUserRequest.getAdmin();

        AdminPanel adminPanel = new LoginPage().open()
                .login(admin.getUsername(), admin.getPassword())
                .getPage(AdminPanel.class);
        StepLogger.log("Проверить, что открылась админка",
                () -> adminPanel.getAdminPanelText().shouldBe(Condition.visible));

        UserDao adminDao = DataBaseSteps.getUserByUsername(admin.getUsername());
        StepLogger.log("Проверить роль админа в БД", () -> {
            assertThat(adminDao.getRole()).isEqualTo(UserRole.ADMIN.name());
        });
    }

    @Test
    @DisplayName("Пользователь может войти с верными данными")
    public void userCanLoginWithCorrectDataTest() {
        CreateUserRequest user = AdminSteps.createUser();

        UserDashboard dashboard = new LoginPage().open()
                .login(user.getUsername(), user.getPassword())
                .getPage(UserDashboard.class);
        StepLogger.log("Проверить приветствие в личном кабинете",
                () -> dashboard.getWelcomeText()
                        .shouldBe(Condition.visible)
                        .shouldHave(Condition.text("Welcome, noname!")));

        UserDao userDao = DataBaseSteps.getUserByUsername(user.getUsername());
        StepLogger.log("Проверить роль и имя пользователя в БД", () -> {
            assertThat(userDao.getRole()).isEqualTo(UserRole.USER.name());
            assertThat(userDao.getName()).isNull();
        });
    }

    @Test
    @DisplayName("Пользователь не может войти с неверным паролем")
    public void userCannotLoginWithWrongPasswordTest() {
        CreateUserRequest user = AdminSteps.createUser();
        String wrongPassword = RandomModelGenerator.generate(CreateUserRequest.class).getPassword();

        new LoginPage().open().login(user.getUsername(), wrongPassword)
                .checkAlertMessageAndAccept(BankAlert.INVALID_CREDENTIALS.getMessage())
                .checkUserIsNotLoggedIn();
    }
}
