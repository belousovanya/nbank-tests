package iteration1.ui;

import api.dao.UserDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.models.comparison.ModelAssertions;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import common.BaseUiTest;
import common.annotations.AdminSession;
import common.helpers.StepLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ui.elements.UserBage;
import ui.pages.AdminPanel;
import ui.pages.BankAlert;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateUserTest extends BaseUiTest {

    @Test
    @DisplayName("Админ может создать пользователя")
    @AdminSession
    public void adminCanCreateUserTest() {
        CreateUserRequest newUser = RandomModelGenerator.generate(CreateUserRequest.class);

        UserBage newUserBage = new AdminPanel().open()
                .createUser(newUser.getUsername(), newUser.getPassword())
                .checkAlertMessageAndAccept(BankAlert.USER_CREATED_SUCCESSFULLY.getMessage())
                .waitForUserByUsername(newUser.getUsername());

        StepLogger.log("Проверить роль нового пользователя в списке", () -> {
            assertThat(newUserBage.getRole())
                    .as("Роль нового пользователя в списке All Users")
                    .isEqualTo(newUser.getRole());
        });

        CreateUserResponse createdUser = AdminSteps.getAllUsers().stream()
                .filter(user -> user.getUsername().equals(newUser.getUsername()))
                .findFirst()
                .orElseThrow();

        StepLogger.log("Сверить введённые данные с пользователем из API",
                () -> ModelAssertions.assertThatModels(newUser, createdUser).match());

        UserDao userDao = DataBaseSteps.getUserByUsername(newUser.getUsername());
        StepLogger.log("Сверить пользователя из API с БД",
                () -> DaoAndModelAssertions.assertThat(createdUser, userDao).match());
    }

    @Test
    @DisplayName("Админ не может создать пользователя со слишком коротким логином")
    @AdminSession
    public void adminCannotCreateUserWithInvalidDataTest() {
        CreateUserRequest existingUser = AdminSteps.createUser();

        CreateUserRequest newUser = RandomModelGenerator.generate(CreateUserRequest.class);
        newUser.setUsername("a");

        AdminPanel adminPanel = new AdminPanel().open()
                .createUser(newUser.getUsername(), newUser.getPassword())
                .checkAlertMessageAndAccept(BankAlert.USERNAME_MUST_BE_BETWEEN_3_AND_15_CHARACTERS.getMessage());

        adminPanel.waitForUserByUsername(existingUser.getUsername());

        StepLogger.log("Проверить, что пользователя нет в списке на странице", () -> {
            assertThat(adminPanel.findUserByUsername(newUser.getUsername()))
                    .as("Пользователь с невалидным username не должен появиться в списке All Users")
                    .isNull();
        });

        long usersWithSameUsernameAsNewUser = AdminSteps.getAllUsers().stream()
                .filter(user -> user.getUsername().equals(newUser.getUsername()))
                .count();

        StepLogger.log("Проверить, что пользователя нет в ответе API", () -> {
            assertThat(usersWithSameUsernameAsNewUser).isZero();
        });

        StepLogger.log("Проверить, что пользователя нет в БД", () -> {
            assertThat(DataBaseSteps.getUserByUsername(newUser.getUsername())).isNull();
        });
    }
}
