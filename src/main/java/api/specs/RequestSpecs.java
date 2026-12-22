package api.specs;

import api.configs.Config;
import api.constants.AuthConstants;
import api.models.CreateUserRequest;
import api.models.LoginUserRequest;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import com.github.viclovsky.swagger.coverage.FileSystemOutputWriter;
import com.github.viclovsky.swagger.coverage.SwaggerCoverageV3RestAssured;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.github.viclovsky.swagger.coverage.SwaggerCoverageConstants.OUTPUT_DIRECTORY;

public class RequestSpecs {
    private static final Map<String, String> authHeaders = new ConcurrentHashMap<>();

    private RequestSpecs() {
    }

    private static RequestSpecBuilder defaultRequestBuilder() {
        return new RequestSpecBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilters(List.of(new RequestLoggingFilter(),
                        new ResponseLoggingFilter(),
                        new AllureRestAssured(),
                        new SwaggerCoverageV3RestAssured(
                                new FileSystemOutputWriter(Paths.get("target", OUTPUT_DIRECTORY)))))
                .setBaseUri(Config.getProperty(Config.SERVER));
    }

    public static RequestSpecification unauthSpec() {
        return defaultRequestBuilder().build();
    }

    public static RequestSpecification adminSpec() {
        CreateUserRequest admin = CreateUserRequest.getAdmin();

        return authAsUser(admin.getUsername(), admin.getPassword());
    }

    public static RequestSpecification withAuthHeader(String authHeader) {
        return defaultRequestBuilder()
                .addHeader(AuthConstants.HEADER_AUTHORIZATION, authHeader)
                .build();
    }

    public static RequestSpecification authAsUser(String username, String password) {
        return defaultRequestBuilder()
                .addHeader("Authorization", getUserAuthHeader(username, password))
                .build();
    }

    public static String getUserAuthHeader(String username, String password) {
        // computeIfAbsent атомарный: если два потока одновременно попросят токен одного юзера,
        // логин выполнится один раз, а второй поток получит уже готовый токен
        return authHeaders.computeIfAbsent(username, name -> new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.LOGIN,
                ResponseSpecs.requestReturnsOK())
                .post(LoginUserRequest.builder().username(name).password(password).build())
                .extract()
                .header("Authorization"));
    }
}