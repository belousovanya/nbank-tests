package iteration1.api;

import common.BaseTest;
import api.constants.UserError;
import api.dao.UserDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.models.CustomerResponse;
import api.models.UserRole;
import api.models.comparison.ModelAssertions;
import common.helpers.StepLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.ValidatedRequests;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class CreateUserTest extends BaseTest {
    private static final String VALID_USERNAME = "validuser";
    private static final String VALID_PASSWORD = "Password33$";
    private static final String VALID_ROLE = UserRole.USER.name();
    private static final String INVALID_ROLE = "EDITOR";

    @Test
    @DisplayName("Админ может создать пользователя с верными данными")
    public void adminCanCreateUserWithCorrectData() {
        CreateUserRequest createUserRequest = RandomModelGenerator.generate(CreateUserRequest.class);

        CreateUserResponse createdUser = new ValidatedRequests(RequestSpecs.adminSpec())
                .<CreateUserResponse>request(Endpoint.ADMIN_USER)
                .post(createUserRequest);

        // username и role сравниваются по правилам из model-comparison.properties
        StepLogger.log("Сверить запрос с ответом",
                () -> ModelAssertions.assertThatModels(createUserRequest, createdUser).match());
        // пароль возвращается захэшированным, поэтому он НЕ должен совпадать с исходным
        // сравниваем сами, а не через isNotEqualTo, чтобы пароль не попал в отчёт
        StepLogger.log("Проверить, что пароль в ответе не совпадает с исходным", () -> {
            softly.assertThat(Objects.equals(createdUser.getPassword(), createUserRequest.getPassword()))
                    .as("Пароль в ответе совпадает с исходным")
                    .isFalse();
        });

        CustomerResponse profile = new UserSteps(
                RequestSpecs.authAsUser(createUserRequest.getUsername(), createUserRequest.getPassword()))
                .getProfile();

        StepLogger.log("Сверить ответ с профилем",
                () -> ModelAssertions.assertThatModels(createdUser, profile).match());

        // проверка через БД: в таблице customers появилась строка с теми же данными
        UserDao userDao = DataBaseSteps.getUserByUsername(createUserRequest.getUsername());
        StepLogger.log("Сверить ответ с пользователем в БД",
                () -> DaoAndModelAssertions.assertThat(createdUser, userDao).match());
    }

    public static Stream<Arguments> userInvalidData() {
        return Stream.of(
                // username
                Arguments.of("   ", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин из пробелов", List.of(UserError.USERNAME_BLANK, UserError.USERNAME_INVALID_CHARS))),
                Arguments.of("ab", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин короче 3 символов", List.of(UserError.USERNAME_LENGTH))),
                Arguments.of("abcdefghijklmnop", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин длиннее 15 символов", List.of(UserError.USERNAME_LENGTH))),
                Arguments.of("abc$", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин с символом $", List.of(UserError.USERNAME_INVALID_CHARS))),
                Arguments.of("abc%", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин с символом %", List.of(UserError.USERNAME_INVALID_CHARS))),
                Arguments.of("abc^", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин с символом ^", List.of(UserError.USERNAME_INVALID_CHARS))),
                Arguments.of("abc&", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин с символом &", List.of(UserError.USERNAME_INVALID_CHARS))),
                Arguments.of("abc*", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин с символом *", List.of(UserError.USERNAME_INVALID_CHARS))),
                Arguments.of("abc(", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин с символом (", List.of(UserError.USERNAME_INVALID_CHARS))),
                Arguments.of("abc)", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин с символом )", List.of(UserError.USERNAME_INVALID_CHARS))),
                Arguments.of("abc@", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин с символом @", List.of(UserError.USERNAME_INVALID_CHARS))),
                Arguments.of("abc#", VALID_PASSWORD, VALID_ROLE,
                        Named.of("логин с символом #", List.of(UserError.USERNAME_INVALID_CHARS))),

                // password
                Arguments.of(VALID_USERNAME, "", VALID_ROLE,
                        Named.of("пустой пароль", List.of(UserError.PASSWORD_BLANK, UserError.PASSWORD_INVALID))),
                Arguments.of(VALID_USERNAME, "Aa1!abc", VALID_ROLE,
                        Named.of("пароль короче 8 символов", List.of(UserError.PASSWORD_INVALID))),
                Arguments.of(VALID_USERNAME, "Password!", VALID_ROLE,
                        Named.of("пароль без цифр", List.of(UserError.PASSWORD_INVALID))),
                Arguments.of(VALID_USERNAME, "PASSWORD33!", VALID_ROLE,
                        Named.of("пароль без строчных букв", List.of(UserError.PASSWORD_INVALID))),
                Arguments.of(VALID_USERNAME, "password33!", VALID_ROLE,
                        Named.of("пароль без заглавных букв", List.of(UserError.PASSWORD_INVALID))),
                Arguments.of(VALID_USERNAME, "Password33", VALID_ROLE,
                        Named.of("пароль без спецсимвола", List.of(UserError.PASSWORD_INVALID))),
                Arguments.of(VALID_USERNAME, "Password 33!", VALID_ROLE,
                        Named.of("пароль с пробелом", List.of(UserError.PASSWORD_INVALID))),

                // role
                Arguments.of(VALID_USERNAME, VALID_PASSWORD, INVALID_ROLE,
                        Named.of("несуществующая роль", List.of(UserError.ROLE_INVALID)))
        );
    }

    @MethodSource("userInvalidData")
    @DisplayName("Админ не может создать пользователя с неверными данными")
    @ParameterizedTest(name = "[{index}] {3}")
    public void adminCanNotCreateUserWithInvalidData(String username, String password, String role, List<UserError> expectedErrors) {
        CreateUserRequest createUserRequest = CreateUserRequest.builder()
                .username(username)
                .password(password)
                .role(role)
                .build();

        String errorField = expectedErrors.getFirst().getField();
        List<String> errorMessages = expectedErrors.stream()
                .map(UserError::getMessage)
                .toList();

        new CrudRequester(
                RequestSpecs.adminSpec(),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsBadRequest(errorField, errorMessages))
                .post(createUserRequest);

        List<CustomerResponse> users = new ValidatedRequests(RequestSpecs.adminSpec())
                .<CustomerResponse>request(Endpoint.ADMIN_ALL_USERS)
                .getAll();
        StepLogger.log("Проверить, что пользователя нет в списке всех пользователей",
                () -> softly.assertThat(users)
                        .extracting(CustomerResponse::getUsername)
                        .doesNotContain(username));

        // проверка через БД: пользователь не создался
        StepLogger.log("Проверить, что пользователя нет в БД", () -> {
            softly.assertThat(DataBaseSteps.getUserByUsername(username)).isNull();
        });
    }

    @Test
    @DisplayName("Обычный пользователь не может создать пользователя")
    public void userCannotCreateUser() {
        CreateUserRequest user = AdminSteps.createUser();
        CreateUserRequest newUser = RandomModelGenerator.generate(CreateUserRequest.class);

        new CrudRequester(
                RequestSpecs.authAsUser(user.getUsername(), user.getPassword()),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsForbidden())
                .post(newUser);

        StepLogger.log("Проверить, что пользователя нет в БД", () -> {
            softly.assertThat(DataBaseSteps.getUserByUsername(newUser.getUsername())).isNull();
        });
    }

    @Test
    @DisplayName("Обычный пользователь не может получить список пользователей")
    public void userCannotGetAllUsers() {
        CreateUserRequest user = AdminSteps.createUser();

        new CrudRequester(
                RequestSpecs.authAsUser(user.getUsername(), user.getPassword()),
                Endpoint.ADMIN_ALL_USERS,
                ResponseSpecs.requestReturnsForbidden())
                .getAll();
    }
}
