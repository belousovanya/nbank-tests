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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.ValidatedRequests;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.DataBaseSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;

import java.util.List;
import java.util.stream.Stream;

public class CreateUserTest extends BaseTest {
    private static final String VALID_USERNAME = "validuser";
    private static final String VALID_PASSWORD = "Password33$";
    private static final String VALID_ROLE = UserRole.USER.name();
    private static final String INVALID_ROLE = "EDITOR";

    @Test
    public void adminCanCreateUserWithCorrectData() {
        CreateUserRequest createUserRequest = RandomModelGenerator.generate(CreateUserRequest.class);

        CreateUserResponse createdUser = new ValidatedRequests(RequestSpecs.adminSpec())
                .<CreateUserResponse>request(Endpoint.ADMIN_USER)
                .post(createUserRequest);

        // username и role сравниваются по правилам из model-comparison.properties
        ModelAssertions.assertThatModels(createUserRequest, createdUser).match();
        // пароль возвращается захэшированным, поэтому он НЕ должен совпадать с исходным
        softly.assertThat(createdUser.getPassword()).isNotEqualTo(createUserRequest.getPassword());

        CustomerResponse profile = new UserSteps(
                RequestSpecs.authAsUser(createUserRequest.getUsername(), createUserRequest.getPassword()))
                .getProfile();

        ModelAssertions.assertThatModels(createdUser, profile).match();

        // проверка через БД: в таблице customers появилась строка с теми же данными
        UserDao userDao = DataBaseSteps.getUserByUsername(createUserRequest.getUsername());
        DaoAndModelAssertions.assertThat(createdUser, userDao).match();
    }

    public static Stream<Arguments> userInvalidData() {
        return Stream.of(
                // username
                Arguments.of("   ", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_BLANK, UserError.USERNAME_INVALID_CHARS)),
                Arguments.of("ab", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_LENGTH)),
                Arguments.of("abcdefghijklmnop", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_LENGTH)),
                Arguments.of("abc$", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_INVALID_CHARS)),
                Arguments.of("abc%", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_INVALID_CHARS)),
                Arguments.of("abc^", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_INVALID_CHARS)),
                Arguments.of("abc&", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_INVALID_CHARS)),
                Arguments.of("abc*", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_INVALID_CHARS)),
                Arguments.of("abc(", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_INVALID_CHARS)),
                Arguments.of("abc)", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_INVALID_CHARS)),
                Arguments.of("abc@", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_INVALID_CHARS)),
                Arguments.of("abc#", VALID_PASSWORD, VALID_ROLE, List.of(UserError.USERNAME_INVALID_CHARS)),

                // password
                Arguments.of(VALID_USERNAME, "", VALID_ROLE, List.of(UserError.PASSWORD_BLANK, UserError.PASSWORD_INVALID)),
                Arguments.of(VALID_USERNAME, "Aa1!abc", VALID_ROLE, List.of(UserError.PASSWORD_INVALID)),      // 7 символов
                Arguments.of(VALID_USERNAME, "Password!", VALID_ROLE, List.of(UserError.PASSWORD_INVALID)),    // без цифр
                Arguments.of(VALID_USERNAME, "PASSWORD33!", VALID_ROLE, List.of(UserError.PASSWORD_INVALID)),  // без строчных букв
                Arguments.of(VALID_USERNAME, "password33!", VALID_ROLE, List.of(UserError.PASSWORD_INVALID)),  // без заглавных букв
                Arguments.of(VALID_USERNAME, "Password33", VALID_ROLE, List.of(UserError.PASSWORD_INVALID)),   // без спецсимвола
                Arguments.of(VALID_USERNAME, "Password 33!", VALID_ROLE, List.of(UserError.PASSWORD_INVALID)), // с пробелом

                // role
                Arguments.of(VALID_USERNAME, VALID_PASSWORD, INVALID_ROLE, List.of(UserError.ROLE_INVALID))
        );
    }

    @MethodSource("userInvalidData")
    @ParameterizedTest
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
        softly.assertThat(users)
                .extracting(CustomerResponse::getUsername)
                .doesNotContain(username);

        // проверка через БД: пользователь не создался
        softly.assertThat(DataBaseSteps.getUserByUsername(username)).isNull();
    }
}
