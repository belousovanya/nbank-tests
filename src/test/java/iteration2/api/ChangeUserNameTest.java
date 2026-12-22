package iteration2.api;

import common.BaseTest;
import common.annotations.Bug;
import api.generators.RandomData;
import api.generators.RandomModelGenerator;
import common.helpers.StepLogger;
import io.qameta.allure.Issue;
import io.restassured.specification.RequestSpecification;
import api.models.CreateUserRequest;
import api.models.CustomerNameRequest;
import api.models.CustomerResponse;
import api.models.UpdateProfileResponse;
import api.dao.UserDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.models.comparison.ModelAssertions;
import org.apache.commons.lang3.RandomStringUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.ValidatedRequests;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;

import java.util.stream.Stream;


// Баг-трекер: https://github.com/belousovanya/nbank-tests/issues/33
@Issue("33")
@Disabled("Баг бэкенда: новое имя не сохраняется (образ with_fraud_check_with_transfer_fix)")
@Bug("PUT /customer/profile возвращает 200 и новое имя, но GET /customer/profile после этого отдаёт name = null")
public class ChangeUserNameTest extends BaseTest {
    private CreateUserRequest user;
    private String initialName;
    private RequestSpecification userSpec;
    private UserSteps userSteps;

    @BeforeEach
    public void prepareUser() {
        user = AdminSteps.createUser();
        userSpec = RequestSpecs.authAsUser(user.getUsername(), user.getPassword());
        userSteps = new UserSteps(userSpec);

        initialName = RandomModelGenerator.generate(CustomerNameRequest.class).getName();
        userSteps.changeName(initialName);
    }

    @Test
    @DisplayName("Пользователь может сменить имя на имя из двух слов")
    public void userCanChangeNameToTwoWords() {
        CustomerNameRequest updateRequest = RandomModelGenerator.generate(CustomerNameRequest.class);

        UpdateProfileResponse updateResponse = new ValidatedRequests(userSpec)
                .<UpdateProfileResponse>request(Endpoint.UPDATE_PROFILE)
                .put(updateRequest);

        CustomerResponse profile = userSteps.getProfile();

        StepLogger.log("Проверить имя в ответе", () -> {
            softly.assertThat(updateResponse.getCustomer().getName()).isEqualTo(updateRequest.getName());
        });
        StepLogger.log("Сверить ответ на смену имени с профилем",
                () -> ModelAssertions.assertThatModels(updateResponse.getCustomer(), profile).match());

        UserDao userDao = DataBaseSteps.getUserByUsername(user.getUsername());
        StepLogger.log("Проверить имя в БД", () -> {
            softly.assertThat(userDao.getName()).isEqualTo(updateRequest.getName());
        });
        StepLogger.log("Сверить профиль с пользователем в БД",
                () -> DaoAndModelAssertions.assertThat(profile, userDao).match());
    }

    public static Stream<String> invalidNames() {
        return Stream.of(
                RandomData.getNamePart(),
                RandomData.getName() + " " + RandomData.getNamePart(),
                RandomData.getName() + RandomStringUtils.randomNumeric(1),
                RandomData.getNamePart() + "-" + RandomData.getNamePart(),
                RandomData.getNamePart() + "  " + RandomData.getNamePart(),
                ""
        );
    }

    @DisplayName("Пользователь не может сменить имя на недопустимое")
    @ParameterizedTest(name = "[{index}] имя ''{0}''")
    @MethodSource("invalidNames")
    public void userCannotChangeNameToInvalidValue(String invalidName) {
        CustomerNameRequest updateRequest = CustomerNameRequest.builder()
                .name(invalidName)
                .build();

        new CrudRequester(userSpec, Endpoint.UPDATE_PROFILE, ResponseSpecs.requestReturnsBadRequest())
                .put(updateRequest);

        StepLogger.log("Проверить, что имя в профиле не изменилось", () -> {
            softly.assertThat(userSteps.getProfile().getName()).isEqualTo(initialName);
        });

        // проверка через БД: невалидное имя не записалось, в customers осталось прежнее
        UserDao userDao = DataBaseSteps.getUserByUsername(user.getUsername());
        StepLogger.log("Проверить, что имя в БД не изменилось", () -> {
            softly.assertThat(userDao.getName()).isEqualTo(initialName);
        });
    }
}
