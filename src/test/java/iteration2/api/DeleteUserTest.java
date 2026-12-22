package iteration2.api;

import api.models.CreateUserRequest;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.BaseTest;
import common.helpers.StepLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class DeleteUserTest extends BaseTest {
    private static final long NONEXISTENT_USER_ID = Long.MAX_VALUE;

    private CreateUserRequest user;
    private long userId;

    @BeforeEach
    public void prepareUser() {
        user = AdminSteps.createUser();
        userId = DataBaseSteps.getUserByUsername(user.getUsername()).getId();
    }

    @Test
    @DisplayName("Админ может удалить пользователя")
    public void adminCanDeleteUser() {
        new CrudRequester(RequestSpecs.adminSpec(), Endpoint.ADMIN_DELETE_USER, ResponseSpecs.requestReturnsOK())
                .delete(userId);

        StepLogger.log("Проверить, что пользователя больше нет в БД", () -> {
            softly.assertThat(DataBaseSteps.getUserById(userId)).isNull();
        });
    }

    @Test
    @DisplayName("Обычный пользователь не может удалить пользователя")
    public void userCannotDeleteUser() {
        new CrudRequester(
                RequestSpecs.authAsUser(user.getUsername(), user.getPassword()),
                Endpoint.ADMIN_DELETE_USER,
                ResponseSpecs.requestReturnsForbidden())
                .delete(userId);

        StepLogger.log("Проверить, что пользователь остался в БД", () -> {
            softly.assertThat(DataBaseSteps.getUserById(userId)).isNotNull();
        });
    }

    @Test
    @DisplayName("Админ не может удалить несуществующего пользователя")
    public void adminCannotDeleteNonexistentUser() {
        new CrudRequester(RequestSpecs.adminSpec(), Endpoint.ADMIN_DELETE_USER, ResponseSpecs.requestReturnsNotFound())
                .delete(NONEXISTENT_USER_ID);
    }
}
