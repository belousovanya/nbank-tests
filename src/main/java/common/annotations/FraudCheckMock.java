package common.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Поднимает перед тестом WireMock вместо настоящего Fraud Service.
 * Параметры — это ответ, который мок вернёт банку.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface FraudCheckMock {
    String status() default "SUCCESS";

    String decision() default "APPROVED";

    double riskScore() default 0.2;

    String reason() default "Low risk transaction";

    boolean requiresManualReview() default false;

    boolean additionalVerificationRequired() default false;

    int port() default 8090;

    // регулярка для пути, на который банк шлёт запрос; по умолчанию подходит любой путь
    String endpoint() default "/.*";
}
