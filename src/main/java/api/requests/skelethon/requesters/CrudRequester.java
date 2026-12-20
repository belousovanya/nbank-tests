package api.requests.skelethon.requesters;

import api.configs.Config;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import api.models.BaseModel;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.HttpRequest;
import api.requests.skelethon.interfaces.CrudEndpointInterface;
import api.requests.skelethon.interfaces.GetAllEndpointInterface;
import common.helpers.StepLogger;

import static io.restassured.RestAssured.given;

public class CrudRequester extends HttpRequest implements CrudEndpointInterface, GetAllEndpointInterface {
    // Версия API - часть пути, а не базового адреса: так Swagger Coverage видит тот же путь, что и в документации
    private static final String API_VERSION = Config.getProperty(Config.API_VERSION);

    public CrudRequester(RequestSpecification requestSpecification, Endpoint endpoint, ResponseSpecification responseSpecification) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse post() {
        return StepLogger.log("Отправить запрос POST " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .post(API_VERSION + endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public ValidatableResponse post(BaseModel model) {
        return StepLogger.log("Отправить запрос POST " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .body(model)
                .post(API_VERSION + endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public ValidatableResponse getAll() {
        return StepLogger.log("Отправить запрос GET " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .get(API_VERSION + endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public ValidatableResponse get() {
        return StepLogger.log("Отправить запрос GET " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .get(API_VERSION + endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public ValidatableResponse put(BaseModel model) {
        return StepLogger.log("Отправить запрос PUT " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .body(model)
                .put(API_VERSION + endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    // id подставляется вместо {параметра} в адресе эндпоинта
    @Override
    public ValidatableResponse get(long id) {
        return StepLogger.log("Отправить запрос GET " + endpoint.getUrl() + ", id = " + id, () -> given()
                .spec(requestSpecification)
                .get(API_VERSION + endpoint.getUrl(), id)
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public ValidatableResponse delete(long id) {
        return StepLogger.log("Отправить запрос DELETE " + endpoint.getUrl() + ", id = " + id, () -> given()
                .spec(requestSpecification)
                .delete(API_VERSION + endpoint.getUrl(), id)
                .then()
                .assertThat()
                .spec(responseSpecification));
    }
}
