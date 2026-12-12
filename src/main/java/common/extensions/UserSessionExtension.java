package common.extensions;

import api.models.CreateUserRequest;
import api.requests.steps.AdminSteps;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import ui.pages.BasePage;

import java.util.LinkedList;
import java.util.List;

public class UserSessionExtension implements BeforeEachCallback {
    @Override
    public void beforeEach(ExtensionContext context) throws Exception {
        SessionStorage.clear();

        UserSession annotation = context.getRequiredTestMethod().getAnnotation(UserSession.class);
        if (annotation == null) {
            annotation = context.getRequiredTestClass().getAnnotation(UserSession.class);
        }

        if (annotation != null) {
            List<CreateUserRequest> users = new LinkedList<>();
            for (int i = 0; i < annotation.value(); i++) {
                users.add(AdminSteps.createUser());
            }
            SessionStorage.addUsers(users);

            BasePage.authAsUser(SessionStorage.getUser(annotation.auth()));
        }
    }
}
