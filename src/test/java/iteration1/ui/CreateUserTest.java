package iteration1.ui;

import api.constants.AuthConstants;
import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.models.comparison.ModelAssertions;
import api.requests.steps.AdminSteps;
import com.codeborne.selenide.Condition;
import org.junit.jupiter.api.Test;
import ui.pages.AdminPanel;
import ui.pages.BankAlert;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateUserTest extends BaseUiTest {

    @Test
    public void adminCanCreateUserTest() {
        // ШАГ 1: админ залогинился в банке
        CreateUserRequest admin = CreateUserRequest.builder()
                .username(AuthConstants.ADMIN_USERNAME)
                .password(AuthConstants.ADMIN_PASSWORD)
                .build();

        authAsUser(admin);

        // ШАГ 2: админ создает юзера в банке
        CreateUserRequest newUser =
                RandomModelGenerator.generate(CreateUserRequest.class);

        new AdminPanel().open()
                .createUser(newUser.getUsername(), newUser.getPassword())
                .checkAlertMessageAndAccept(
                        BankAlert.USER_CREATED_SUCCESSFULLY.getMessage()
                )
                .getAllUsers()
                .findBy(Condition.exactText(
                        newUser.getUsername() + "\nUSER"
                ))
                .shouldBe(Condition.visible);

        // ШАГ 5: проверка, что юзер создан на API
        CreateUserResponse createdUser = AdminSteps.getAllUsers().stream()
                .filter(user -> user.getUsername().equals(newUser.getUsername()))
                .findFirst()
                .orElseThrow();

        ModelAssertions.assertThatModels(newUser, createdUser).match();
    }

    @Test
    public void adminCannotCreateUserWithInvalidDataTest() {
        // ШАГ 1: админ залогинился в банке
        CreateUserRequest admin = CreateUserRequest.builder()
                .username(AuthConstants.ADMIN_USERNAME)
                .password(AuthConstants.ADMIN_PASSWORD)
                .build();

        authAsUser(admin);

        // ШАГ 2: админ создает юзера в банке
        CreateUserRequest newUser =
                RandomModelGenerator.generate(CreateUserRequest.class);
        newUser.setUsername("a");

        AdminPanel adminPanel = new AdminPanel().open()
                .createUser(newUser.getUsername(), newUser.getPassword());

        // ШАГ 3: проверка, что алерт "Username must be between 3 and 15 characters"
        adminPanel.checkAlertMessageAndAccept(
                BankAlert.USERNAME_MUST_BE_BETWEEN_3_AND_15_CHARACTERS
                        .getMessage()
        );

        // ШАГ 4: проверка, что юзер НЕ отображается на UI
        adminPanel.getAllUsers()
                .findBy(Condition.exactText(
                        newUser.getUsername() + "\nUSER"
                ))
                .shouldNotBe(Condition.exist);

        // ШАГ 5: проверка, что юзер НЕ создан на API
        long usersWithSameUsernameAsNewUser = AdminSteps.getAllUsers().stream()
                .filter(user -> user.getUsername().equals(newUser.getUsername()))
                .count();

        assertThat(usersWithSameUsernameAsNewUser).isZero();
    }
}