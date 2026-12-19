package common.extensions;

import api.configs.Config;
import api.models.FraudCheckResponse;
import common.annotations.FraudCheckMock;
import common.mocks.FraudServiceMock;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;

public class FraudCheckWireMockExtension implements BeforeEachCallback, AfterEachCallback, ParameterResolver {
    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(FraudCheckWireMockExtension.class);
    private static final String MOCK = "fraudServiceMock";

    @Override
    public void beforeEach(ExtensionContext context) {
        FraudCheckMock config = findAnnotation(context);

        FraudServiceMock mock = new FraudServiceMock(
                Integer.parseInt(Config.getProperty("fraudService.mock.port")),
                Config.getProperty("fraudService.mock.endpoint"),
                toResponse(config));
        mock.start(config.behavior());

        context.getStore(NAMESPACE).put(MOCK, mock);
    }

    @Override
    public void afterEach(ExtensionContext context) {
        FraudServiceMock mock = context.getStore(NAMESPACE).remove(MOCK, FraudServiceMock.class);
        if (mock != null) {
            mock.stop();
        }
    }

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return parameterContext.getParameter().getType() == FraudServiceMock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return extensionContext.getStore(NAMESPACE).get(MOCK, FraudServiceMock.class);
    }

    private static FraudCheckMock findAnnotation(ExtensionContext context) {
        return AnnotationSupport.findAnnotation(context.getRequiredTestMethod(), FraudCheckMock.class)
                .or(() -> AnnotationSupport.findAnnotation(context.getRequiredTestClass(), FraudCheckMock.class))
                .orElseThrow(() -> new IllegalStateException("У теста нет аннотации @FraudCheckMock"));
    }

    private static FraudCheckResponse toResponse(FraudCheckMock config) {
        return FraudCheckResponse.builder()
                .status(config.status())
                .decision(config.decision())
                .riskScore(config.riskScore())
                .reason(config.reason())
                .requiresManualReview(config.requiresManualReview())
                .additionalVerificationRequired(config.additionalVerificationRequired())
                .build();
    }
}
