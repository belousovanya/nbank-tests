package api.requests.skelethon;

import api.models.AccountResponse;
import api.models.BaseModel;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.models.CustomerNameRequest;
import api.models.CustomerResponse;
import api.models.DepositRequest;
import api.models.DepositResponse;
import api.models.FraudStatusResponse;
import api.models.LoginUserRequest;
import api.models.LoginUserResponse;
import api.models.TransferRequest;
import api.models.TransferResponse;
import api.models.TransferWithFraudCheckResponse;
import api.models.UpdateProfileResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum Endpoint {
    ADMIN_USER(
            "/admin/users",
            CreateUserRequest.class,
            CreateUserResponse.class,
            HttpStatus.SC_CREATED
    ),

    ADMIN_ALL_USERS(
            "/admin/users",
            BaseModel.class,
            CustomerResponse.class,
            HttpStatus.SC_OK
    ),

    LOGIN(
            "/auth/login",
            LoginUserRequest.class,
            LoginUserResponse.class,
            HttpStatus.SC_OK
    ),

    ACCOUNTS(
            "/accounts",
            BaseModel.class,
            AccountResponse.class,
            HttpStatus.SC_CREATED
    ),

    CUSTOMER_ACCOUNTS(
            "/customer/accounts",
            BaseModel.class,
            AccountResponse.class,
            HttpStatus.SC_OK
    ),

    DEPOSIT(
            "/accounts/deposit",
            DepositRequest.class,
            DepositResponse.class,
            HttpStatus.SC_OK
    ),

    TRANSFER(
            "/accounts/transfer",
            TransferRequest.class,
            TransferResponse.class,
            HttpStatus.SC_OK
    ),

    TRANSFER_WITH_FRAUD_CHECK(
            "/accounts/transfer-with-fraud-check",
            TransferRequest.class,
            TransferWithFraudCheckResponse.class,
            HttpStatus.SC_OK
    ),

    UPDATE_PROFILE(
            "/customer/profile",
            CustomerNameRequest.class,
            UpdateProfileResponse.class,
            HttpStatus.SC_OK
    ),

    GET_PROFILE(
            "/customer/profile",
            BaseModel.class,
            CustomerResponse.class,
            HttpStatus.SC_OK
    ),

    // Бэкенд отвечает простым текстом, поэтому модели ответа нет
    ADMIN_DELETE_USER(
            "/admin/users/{id}",
            BaseModel.class,
            BaseModel.class,
            HttpStatus.SC_OK
    ),

    ACCOUNT_TRANSACTIONS(
            "/accounts/{accountId}/transactions",
            BaseModel.class,
            BaseModel.class,
            HttpStatus.SC_OK
    ),

    FRAUD_STATUS(
            "/accounts/fraud-check/{transactionId}",
            BaseModel.class,
            FraudStatusResponse.class,
            HttpStatus.SC_OK
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
    private final int successStatus;
}