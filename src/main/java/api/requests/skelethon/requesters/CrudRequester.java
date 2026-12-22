package api.requests.skelethon.requesters;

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

    public CrudRequester(RequestSpecification requestSpecification, Endpoint endpoint, ResponseSpecification responseSpecification) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse post() {
        return StepLogger.log("Отправить запрос POST " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .post(endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public ValidatableResponse post(BaseModel model) {
        return StepLogger.log("Отправить запрос POST " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .body(model)
                .post(endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public ValidatableResponse getAll() {
        return StepLogger.log("Отправить запрос GET " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .get(endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public ValidatableResponse get() {
        return StepLogger.log("Отправить запрос GET " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .get(endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public ValidatableResponse put(BaseModel model) {
        return StepLogger.log("Отправить запрос PUT " + endpoint.getUrl(), () -> given()
                .spec(requestSpecification)
                .body(model)
                .put(endpoint.getUrl())
                .then()
                .assertThat()
                .spec(responseSpecification));
    }

    @Override
    public Object delete(long id) {
        return null;
    }
}
