package api.requests.steps;

import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.models.CustomerResponse;
import api.models.comparison.ModelAssertions;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.ValidatedRequests;
import api.requests.skelethon.requesters.ValidatedCrudRequester;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.helpers.StepLogger;

import java.util.List;

public class AdminSteps {

    private AdminSteps() {
    }

    public static CreateUserRequest createUser() {
        CreateUserRequest userRequest =
                RandomModelGenerator.generate(CreateUserRequest.class);

        return StepLogger.log("Админ создаёт пользователя '" + userRequest.getUsername() + "'", () -> {
            CreateUserResponse createdUser =
                    new ValidatedRequests(RequestSpecs.adminSpec())
                            .<CreateUserResponse>request(Endpoint.ADMIN_USER)
                            .post(userRequest);

            CustomerResponse profile =
                    new ValidatedRequests(
                            RequestSpecs.authAsUser(
                                    userRequest.getUsername(),
                                    userRequest.getPassword()
                            )
                    )
                            .<CustomerResponse>request(Endpoint.GET_PROFILE)
                            .get();

            StepLogger.log("Сверить ответ с профилем",
                    () -> ModelAssertions.assertThatModels(createdUser, profile).match());

            return userRequest;
        });
    }

    public static List<CreateUserResponse> getAllUsers() {
        return StepLogger.log("Админ получает список всех пользователей", () -> {
            return new ValidatedCrudRequester<CreateUserResponse>(
                    RequestSpecs.adminSpec(),
                    Endpoint.ADMIN_USER,
                    ResponseSpecs.requestReturnsOK()
            ).getAll();
        });
    }
}