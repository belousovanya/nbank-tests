package iteration2.ui;

import api.generators.RandomData;
import api.requests.steps.DataBaseSteps;
import common.BaseUiTest;
import common.annotations.Bug;
import common.annotations.UserSession;
import common.helpers.StepLogger;
import common.storage.SessionStorage;
import io.qameta.allure.Issue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.EditProfilePage;

import static org.assertj.core.api.Assertions.assertThat;

@UserSession
// Баг-трекер: https://github.com/belousovanya/nbank-tests/issues/33
@Issue("33")
@Disabled("Баг бэкенда: новое имя не сохраняется (образ with_fraud_check_with_transfer_fix)")
@Bug("PUT /customer/profile возвращает 200 и новое имя, но GET /customer/profile после этого отдаёт name = null")
public class ChangeUserNameTest extends BaseUiTest {
    private String initialName;

    @BeforeEach
    public void setInitialName() {
        initialName = RandomData.getName();
        SessionStorage.getSteps().changeName(initialName);
    }

    @Test
    @DisplayName("Пользователь может сменить имя")
    public void userCanChangeName() {
        String newName = RandomData.getName();

        new EditProfilePage().open()
                .checkCurrentName(initialName)
                .changeName(newName)
                .saveChanges()
                .checkAlertMessageAndAccept(BankAlert.NAME_UPDATED_SUCCESSFULLY.getMessage())
                .goToUserDashboard()
                .checkWelcomeText(newName);

        StepLogger.log("Проверить имя в профиле и в БД", () -> {
            assertThat(SessionStorage.getSteps().getProfile().getName()).isEqualTo(newName);

            assertThat(nameInDb()).isEqualTo(newName);
        });
    }

    @Test
    @DisplayName("Пользователь не может сменить имя на одно слово")
    public void userCannotChangeNameToInvalidValue() {
        String newName = RandomData.getNamePart();

        new EditProfilePage().open()
                .checkCurrentName(initialName)
                .changeName(newName)
                .saveChanges()
                .checkAlertMessageAndAccept(BankAlert.NAME_MUST_CONTAIN_TWO_WORDS.getMessage());

        StepLogger.log("Проверить имя в профиле и в БД", () -> {
            assertThat(SessionStorage.getSteps().getProfile().getName()).isEqualTo(initialName);

            assertThat(nameInDb()).isEqualTo(initialName);
        });
    }

    @Test
    @DisplayName("Пользователь не может сохранить пустое имя")
    public void userCannotChangeNameToEmpty() {
        new EditProfilePage().open()
                .checkCurrentName(initialName)
                .clearName()
                .saveChanges()
                .checkAlertMessageAndAccept(BankAlert.PLEASE_ENTER_VALID_NAME.getMessage());

        StepLogger.log("Проверить имя в профиле и в БД", () -> {
            assertThat(SessionStorage.getSteps().getProfile().getName()).isEqualTo(initialName);

            assertThat(nameInDb()).isEqualTo(initialName);
        });
    }

    @Test
    @DisplayName("Пользователь не может сменить имя на такое же")
    public void userCannotChangeNameToSameName() {
        new EditProfilePage().open()
                .checkCurrentName(initialName)
                .changeName(initialName)
                .saveChanges()
                .checkAlertMessageAndAccept(BankAlert.NEW_NAME_IS_SAME_AS_CURRENT.getMessage());

        StepLogger.log("Проверить имя в профиле и в БД", () -> {
            assertThat(SessionStorage.getSteps().getProfile().getName()).isEqualTo(initialName);

            assertThat(nameInDb()).isEqualTo(initialName);
        });
    }

    private String nameInDb() {
        return DataBaseSteps.getUserByUsername(SessionStorage.getUser().getUsername()).getName();
    }
}