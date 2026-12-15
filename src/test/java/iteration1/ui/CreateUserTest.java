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
import org.junit.jupiter.api.Test;
import ui.elements.UserBage;
import ui.pages.AdminPanel;
import ui.pages.BankAlert;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateUserTest extends BaseUiTest {

    @Test
    @AdminSession
    public void adminCanCreateUserTest() {
        CreateUserRequest newUser = RandomModelGenerator.generate(CreateUserRequest.class);

        UserBage newUserBage = new AdminPanel().open()
                .createUser(newUser.getUsername(), newUser.getPassword())
                .checkAlertMessageAndAccept(BankAlert.USER_CREATED_SUCCESSFULLY.getMessage())
                .waitForUserByUsername(newUser.getUsername());

        assertThat(newUserBage.getRole())
                .as("Роль нового пользователя в списке All Users")
                .isEqualTo(newUser.getRole());

        CreateUserResponse createdUser = AdminSteps.getAllUsers().stream()
                .filter(user -> user.getUsername().equals(newUser.getUsername()))
                .findFirst()
                .orElseThrow();

        ModelAssertions.assertThatModels(newUser, createdUser).match();

        UserDao userDao = DataBaseSteps.getUserByUsername(newUser.getUsername());
        DaoAndModelAssertions.assertThat(createdUser, userDao).match();
    }

    @Test
    @AdminSession
    public void adminCannotCreateUserWithInvalidDataTest() {
        CreateUserRequest existingUser = AdminSteps.createUser();

        CreateUserRequest newUser = RandomModelGenerator.generate(CreateUserRequest.class);
        newUser.setUsername("a");

        AdminPanel adminPanel = new AdminPanel().open()
                .createUser(newUser.getUsername(), newUser.getPassword())
                .checkAlertMessageAndAccept(BankAlert.USERNAME_MUST_BE_BETWEEN_3_AND_15_CHARACTERS.getMessage());

        adminPanel.waitForUserByUsername(existingUser.getUsername());

        assertThat(adminPanel.findUserByUsername(newUser.getUsername()))
                .as("Пользователь с невалидным username не должен появиться в списке All Users")
                .isNull();

        long usersWithSameUsernameAsNewUser = AdminSteps.getAllUsers().stream()
                .filter(user -> user.getUsername().equals(newUser.getUsername()))
                .count();

        assertThat(usersWithSameUsernameAsNewUser).isZero();

        assertThat(DataBaseSteps.getUserByUsername(newUser.getUsername())).isNull();
    }
}
