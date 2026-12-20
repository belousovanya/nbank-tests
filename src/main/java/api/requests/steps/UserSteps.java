package api.requests.steps;

import api.models.AccountResponse;
import api.models.CustomerNameRequest;
import api.models.CustomerResponse;
import api.models.DepositRequest;
import api.models.DepositResponse;
import api.models.TransferRequest;
import api.models.TransferWithFraudCheckResponse;
import api.models.UpdateProfileResponse;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.ValidatedRequests;
import api.specs.RequestSpecs;
import common.helpers.StepLogger;
import io.restassured.specification.RequestSpecification;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class UserSteps {
    private final ValidatedRequests requests;

    public UserSteps(RequestSpecification userSpec) {
        this.requests = new ValidatedRequests(userSpec);
    }

    public UserSteps(String username, String password) {
        this(RequestSpecs.authAsUser(username, password));
    }

    public AccountResponse createAccount() {
        return StepLogger.log("Пользователь создаёт счёт", () -> {
            AccountResponse createdAccount = requests.<AccountResponse>request(Endpoint.ACCOUNTS).post();

            assertThat(getAccounts())
                    .extracting(AccountResponse::getId)
                    .contains(createdAccount.getId());

            return createdAccount;
        });
    }

    public List<AccountResponse> getAccounts() {
        return StepLogger.log("Пользователь получает список своих счетов", () -> {
            return requests.<AccountResponse>request(Endpoint.CUSTOMER_ACCOUNTS).getAll();
        });
    }

    public CustomerResponse getProfile() {
        return StepLogger.log("Пользователь получает свой профиль", () -> {
            return requests.<CustomerResponse>request(Endpoint.GET_PROFILE).get();
        });
    }

    public UpdateProfileResponse changeName(String name) {
        return StepLogger.log("Пользователь меняет имя на '" + name + "'", () -> {
            CustomerNameRequest request = CustomerNameRequest.builder().name(name).build();
            UpdateProfileResponse updateResponse = requests.<UpdateProfileResponse>request(Endpoint.UPDATE_PROFILE).put(request);

            assertThat(getProfile().getName()).isEqualTo(name);

            return updateResponse;
        });
    }

    public DepositResponse deposit(int accountId, BigDecimal amount) {
        return StepLogger.log("Пользователь вносит " + amount + " на счёт с id " + accountId, () -> {
            DepositRequest request = DepositRequest.builder()
                    .accountId(accountId)
                    .amount(amount)
                    .build();

            DepositResponse depositResponse = requests.<DepositResponse>request(Endpoint.DEPOSIT).post(request);

            AccountResponse accountFromGet = getAccounts().stream()
                    .filter(account -> account.getId() == accountId)
                    .findFirst()
                    .orElseThrow();
            assertThat(accountFromGet.getBalance()).isEqualByComparingTo(depositResponse.getBalance());

            return depositResponse;
        });
    }

    public TransferWithFraudCheckResponse transferWithFraudCheck(int senderAccountId, int receiverAccountId, BigDecimal amount) {
        return StepLogger.log("Пользователь переводит " + amount + " со счёта с id " + senderAccountId
                + " на счёт с id " + receiverAccountId + " с проверкой на мошенничество", () -> {
            TransferRequest request = TransferRequest.builder()
                    .senderAccountId(senderAccountId)
                    .receiverAccountId(receiverAccountId)
                    .amount(amount)
                    .build();

            return requests.<TransferWithFraudCheckResponse>request(Endpoint.TRANSFER_WITH_FRAUD_CHECK).post(request);
        });
    }
}
