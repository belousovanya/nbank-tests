package iteration2.ui;

import api.generators.RandomData;
import api.models.CreateUserRequest;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import common.BaseUiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.EditProfilePage;
import ui.pages.UserDashboard;

import static org.assertj.core.api.Assertions.assertThat;

public class ChangeUserNameTest extends BaseUiTest {
    private CreateUserRequest user;
    private UserSteps userSteps;
    private String initialName;

    @BeforeEach
    public void prepareUser() {
        user = AdminSteps.createUser();
        userSteps = new UserSteps(RequestSpecs.authAsUser(user.getUsername(), user.getPassword()));

        initialName = RandomData.getName();
        userSteps.changeName(initialName);
    }

    @Test
    public void userCanChangeName() {
        // ШАГ 1: логинимся под пользователем и открываем /edit-profile
        authAsUser(user);

        EditProfilePage editProfilePage = new EditProfilePage().open();

        // ШАГ 2: ждём загрузки профиля, вводим новое имя и сохраняем
        String newName = RandomData.getName();

        editProfilePage.checkCurrentName(initialName);
        editProfilePage.changeName(newName);
        editProfilePage.saveChanges();

        // ШАГ 3: проверка алерта
        editProfilePage.checkAlertMessageAndAccept(
                BankAlert.NAME_UPDATED_SUCCESSFULLY
                        .getMessage()
        );

        // ШАГ 4: проверка имени через API
        assertThat(userSteps.getProfile().getName()).isEqualTo(newName);

        // ШАГ 5: проверка имени на UI
        new UserDashboard().open().checkWelcomeText(newName);
    }

    @Test
    public void userCannotChangeNameToInvalidValue() {
        // ШАГ 1: логинимся под пользователем и открываем /edit-profile
        authAsUser(user);

        EditProfilePage editProfilePage = new EditProfilePage().open();

        // ШАГ 2: ждём загрузки профиля, вводим невалидное имя (одно слово) и сохраняем
        String newName = RandomData.getNamePart();

        editProfilePage.checkCurrentName(initialName);
        editProfilePage.changeName(newName);
        editProfilePage.saveChanges();

        // ШАГ 3: проверка алерта
        editProfilePage.checkAlertMessageAndAccept(
                BankAlert.NAME_MUST_CONTAIN_TWO_WORDS
                        .getMessage()
        );

        // ШАГ 4: проверка через API, что имя не изменилось
        assertThat(userSteps.getProfile().getName()).isEqualTo(initialName);
    }

    @Test
    public void userCannotChangeNameToEmpty() {
        // ШАГ 1: логинимся под пользователем и открываем /edit-profile
        authAsUser(user);

        EditProfilePage editProfilePage = new EditProfilePage().open();

        // ШАГ 2: ждём загрузки профиля и вводим пустое имя
        String newName = "";

        editProfilePage.checkCurrentName(initialName);
        editProfilePage.clearName();
        editProfilePage.changeName(newName);
        editProfilePage.saveChanges();

        // ШАГ 3: проверка алерта
        editProfilePage.checkAlertMessageAndAccept(
                BankAlert.PLEASE_ENTER_VALID_NAME
                        .getMessage()
        );

        // ШАГ 4: проверка через API, что имя не изменилось
        assertThat(userSteps.getProfile().getName()).isEqualTo(initialName);
    }

    @Test
    public void userCannotChangeNameToSameName() {
        // ШАГ 1: логинимся под пользователем и открываем /edit-profile
        authAsUser(user);

        EditProfilePage editProfilePage = new EditProfilePage().open();

        // ШАГ 2: ждём загрузки профиля и вводим то же имя, что сейчас
        editProfilePage.checkCurrentName(initialName);
        editProfilePage.changeName(initialName);
        editProfilePage.saveChanges();

        // ШАГ 3: проверка алерта
        editProfilePage.checkAlertMessageAndAccept(
                BankAlert.NEW_NAME_IS_SAME_AS_CURRENT
                        .getMessage()
        );

        // ШАГ 4: проверка через API, что имя не изменилось
        assertThat(userSteps.getProfile().getName()).isEqualTo(initialName);
    }
}
