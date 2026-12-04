package iteration1.ui;

import api.models.AccountResponse;
import api.models.CreateUserRequest;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import common.BaseUiTest;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.UserDashboard;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateAccountTest extends BaseUiTest {

    @Test
    public void userCanCreateAccountTest() {
        // ШАГИ ПО НАСТРОЙКЕ ОКРУЖЕНИЯ
        // ШАГ 1: админ логинится в банке
        // ШАГ 2: админ создает юзера
        // ШАГ 3: юзер логинится в банке
        CreateUserRequest user = AdminSteps.createUser();

        authAsUser(user);

        // ШАГИ ТЕСТА
        // ШАГ 4: юзер создает аккаунт
        // ШАГ 5: проверка, что аккаунт создался на UI
        new UserDashboard().open()
                .createNewAccount()
                .checkAlertMessageAndAccept(
                        BankAlert.NEW_ACCOUNT_CREATED.getMessage()
                );

        // ШАГ 6: проверка, что аккаунт был создан на API
        UserSteps userSteps = new UserSteps(
                RequestSpecs.authAsUser(
                        user.getUsername(),
                        user.getPassword()
                )
        );

        List<AccountResponse> existingUserAccounts = userSteps.getAccounts();

        assertThat(existingUserAccounts).hasSize(1);

        AccountResponse createdAccount = existingUserAccounts.getFirst();

        assertThat(createdAccount).isNotNull();
        assertThat(createdAccount.getBalance()).isZero();
    }
}