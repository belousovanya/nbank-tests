package iteration1.api;

import api.dao.AccountDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.requests.steps.DataBaseSteps;
import common.helpers.StepLogger;
import io.restassured.specification.RequestSpecification;
import api.models.AccountResponse;
import api.models.CreateUserRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.ValidatedRequests;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateAccountTest {
    @Test
    @DisplayName("Пользователь может создать счёт")
    public void userCanCreateAccountTest() {
        CreateUserRequest user = AdminSteps.createUser();
        RequestSpecification userSpec = RequestSpecs.authAsUser(user.getUsername(), user.getPassword());
        UserSteps userSteps = new UserSteps(userSpec);

        AccountResponse createdAccount = new ValidatedRequests(userSpec)
                .<AccountResponse>request(Endpoint.ACCOUNTS)
                .post();

        List<AccountResponse> userAccounts = userSteps.getAccounts();

        StepLogger.log("Проверить, что новый счёт есть в списке счетов", () -> {
            assertThat(userAccounts)
                    .extracting(AccountResponse::getId)
                    .contains(createdAccount.getId());
        });

        // проверка через БД: в таблице accounts есть счёт с теми же данными и он принадлежит этому пользователю
        AccountDao accountDao = DataBaseSteps.getAccountByAccountNumber(createdAccount.getAccountNumber());
        StepLogger.log("Сверить созданный счёт с БД",
                () -> DaoAndModelAssertions.assertThat(createdAccount, accountDao).match());
        StepLogger.log("Проверить, что счёт в БД принадлежит пользователю", () -> {
            assertThat(accountDao.getCustomerId()).isEqualTo(userSteps.getProfile().getId());
        });
    }
}
