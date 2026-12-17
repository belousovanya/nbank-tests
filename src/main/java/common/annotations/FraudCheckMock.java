package common.annotations;

import api.constants.FraudDecision;
import common.extensions.FraudCheckWireMockExtension;
import common.mocks.FraudServiceBehavior;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.ResourceLock;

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
@ExtendWith(FraudCheckWireMockExtension.class)
@ResourceLock("fraud-service-mock")
public @interface FraudCheckMock {
    String status() default "SUCCESS";

    FraudDecision decision() default FraudDecision.APPROVED;

    double riskScore() default 0.2;

    String reason() default "Low risk transaction";

    boolean requiresManualReview() default false;

    boolean additionalVerificationRequired() default false;

    FraudServiceBehavior behavior() default FraudServiceBehavior.RESPONDS;
}
