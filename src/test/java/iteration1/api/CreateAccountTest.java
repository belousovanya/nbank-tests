package iteration1.api;

import io.restassured.specification.RequestSpecification;
import api.models.AccountResponse;
import api.models.CreateUserRequest;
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
    public void userCanCreateAccountTest() {
        CreateUserRequest user = AdminSteps.createUser();
        RequestSpecification userSpec = RequestSpecs.authAsUser(user.getUsername(), user.getPassword());

        AccountResponse createdAccount = new ValidatedRequests(userSpec)
                .<AccountResponse>request(Endpoint.ACCOUNTS)
                .post();

        List<AccountResponse> userAccounts = new UserSteps(userSpec).getAccounts();

        assertThat(userAccounts)
                .extracting(AccountResponse::getId)
                .contains(createdAccount.getId());
    }
}