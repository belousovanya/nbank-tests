package iteration1.api;

import api.dao.UserDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.models.CreateUserRequest;
import api.models.CustomerResponse;
import api.models.LoginUserRequest;
import api.models.LoginUserResponse;
import api.models.UserRole;
import api.requests.steps.DataBaseSteps;
import common.BaseTest;
import api.constants.AuthConstants;
import common.helpers.StepLogger;
import io.restassured.response.ValidatableResponse;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.ValidatedRequests;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;

import java.util.List;

public class LoginUserTest extends BaseTest {
    @Test
    @DisplayName("Админ может получить токен авторизации")
    public void adminCanGenerateAuthTokenTest() {
        CreateUserRequest admin = CreateUserRequest.getAdmin();

        LoginUserRequest adminLogin = LoginUserRequest.builder()
                .username(admin.getUsername())
                .password(admin.getPassword())
                .build();

        ValidatableResponse loginResponse = new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.LOGIN,
                ResponseSpecs.requestReturnsOK())
                .post(adminLogin);

        LoginUserResponse response = loginResponse.extract().as(LoginUserResponse.class);
        String authHeader = loginResponse.extract().header(AuthConstants.HEADER_AUTHORIZATION);

        StepLogger.log("Проверить логин и роль в ответе", () -> {
            softly.assertThat(response.getUsername()).isEqualTo(admin.getUsername());
            softly.assertThat(response.getRole()).isEqualTo(UserRole.ADMIN.name());
        });

        List<CustomerResponse> users = new ValidatedRequests(RequestSpecs.withAuthHeader(authHeader))
                .<CustomerResponse>request(Endpoint.ADMIN_ALL_USERS)
                .getAll();
        StepLogger.log("Проверить, что админ видит список пользователей",
                () -> softly.assertThat(users).isNotEmpty());

        UserDao adminDao = DataBaseSteps.getUserByUsername(admin.getUsername());
        StepLogger.log("Сверить ответ на логин с админом в БД",
                () -> DaoAndModelAssertions.assertThat(response, adminDao).match());
    }

    @Test
    @DisplayName("Пользователь может получить токен авторизации")
    public void userCanGenerateAuthTokenTest() {
        CreateUserRequest user = AdminSteps.createUser();

        LoginUserRequest loginRequest = LoginUserRequest.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .build();

        String authHeader = new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.LOGIN,
                ResponseSpecs.requestReturnsOK())
                .post(loginRequest)
                .header(AuthConstants.HEADER_AUTHORIZATION, Matchers.notNullValue())
                .extract()
                .header(AuthConstants.HEADER_AUTHORIZATION);

        CustomerResponse profile = new UserSteps(RequestSpecs.withAuthHeader(authHeader)).getProfile();
        StepLogger.log("Проверить, что токен принадлежит пользователю", () -> {
            softly.assertThat(profile.getUsername()).isEqualTo(user.getUsername());
        });

        UserDao userDao = DataBaseSteps.getUserByUsername(user.getUsername());
        StepLogger.log("Сверить профиль с пользователем в БД",
                () -> DaoAndModelAssertions.assertThat(profile, userDao).match());
    }

    @Test
    @DisplayName("Пользователь не может войти с неверным паролем")
    public void userCannotLoginWithWrongPassword() {
        CreateUserRequest user = AdminSteps.createUser();

        LoginUserRequest loginRequest = LoginUserRequest.builder()
                .username(user.getUsername())
                .password(user.getPassword() + "1")
                .build();

        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.LOGIN,
                ResponseSpecs.requestReturnsUnauthorized())
                .post(loginRequest)
                .header(AuthConstants.HEADER_AUTHORIZATION, Matchers.nullValue());
    }
}
