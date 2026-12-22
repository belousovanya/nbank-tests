package ui.pages;

import api.configs.Config;
import api.models.CreateUserRequest;
import api.specs.RequestSpecs;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;
import common.helpers.ScreenshotHelper;
import common.helpers.StepLogger;
import org.openqa.selenium.Alert;
import ui.elements.BaseElement;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

import static com.codeborne.selenide.Selenide.*;
import static org.assertj.core.api.Assertions.assertThat;

public abstract class BasePage<T extends BasePage> {
    private static final Duration ALERT_TIMEOUT = Duration.ofMillis(Long.parseLong(Config.getProperty("uiAlertTimeout")));

    protected final SelenideElement usernameInput = $(Selectors.byAttribute("placeholder", "Username"));
    protected final SelenideElement passwordInput = $(Selectors.byAttribute("placeholder", "Password"));

    public abstract String url();

    public T open() {
        return StepLogger.log("Открыть страницу " + url(),
                () -> Selenide.open(url(), (Class<T>) this.getClass()));
    }

    public <T extends BasePage> T getPage(Class<T> pageClass) {
        return Selenide.page(pageClass);
    }

    public T checkAlertMessageAndAccept(String bankAlert) {
        return checkAlertMessageAndAccept(bankAlert, ALERT_TIMEOUT);
    }

    protected T checkAlertMessageAndAccept(String bankAlert, Duration timeout) {
        return StepLogger.log("Проверить и закрыть алерт: " + bankAlert, () -> {
            Alert alert = switchTo().alert(timeout);
            assertThat(alert.getText()).contains(bankAlert);
            alert.accept();
            // пока алерт открыт, снять экран нельзя, поэтому снимаем страницу сразу после закрытия
            ScreenshotHelper.attachScreenshot();
            return (T) this;
        });
    }

    public static void authAsUser(String username, String password) {
        StepLogger.log("Авторизоваться в браузере как '" + username + "'", () -> {
            Selenide.open("/");
            String userAuthHeader = RequestSpecs.getUserAuthHeader(username, password);
            executeJavaScript("localStorage.setItem('authToken', arguments[0]);", userAuthHeader);
        });
    }

    public static void authAsUser(CreateUserRequest createUserRequest) {
        authAsUser(createUserRequest.getUsername(), createUserRequest.getPassword());
    }

    // ElementCollection -> List<BaseElement>
    protected <T extends BaseElement> List<T> generatePageElements(ElementsCollection elementsCollection, Function<SelenideElement, T> constructor) {
        return elementsCollection.stream().map(constructor).toList();
    }
}