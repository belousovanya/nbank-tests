package common;

import api.configs.Config;
import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import common.extensions.AdminSessionExtension;
import common.extensions.AllureSelenideExtension;
import common.extensions.BrowserMatchExtension;
import common.extensions.EnvironmentMatchExtension;
import common.extensions.UserSessionExtension;
import common.helpers.StepLogger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.UnexpectedAlertBehaviour;
import org.openqa.selenium.remote.CapabilityType;

import java.util.Map;

@ExtendWith(AllureSelenideExtension.class)
@ExtendWith(AdminSessionExtension.class)
@ExtendWith(UserSessionExtension.class)
@ExtendWith(BrowserMatchExtension.class)
@ExtendWith(EnvironmentMatchExtension.class)
public class BaseUiTest extends BaseTest {
    static {
        Configuration.remote = Config.getProperty("uiRemote");
        Configuration.baseUrl = Config.getProperty("uiBaseUrl");
        Configuration.browser = Config.getProperty("browser");
        Configuration.browserSize = browserSizeFor(Config.getProperty("environment"));
        Configuration.timeout = Long.parseLong(Config.getProperty("uiTimeout"));
        Configuration.headless = true;

        Configuration.browserCapabilities.setCapability("selenoid:options",
                Map.of("enableVNC", true, "enableLog", true)
        );
        // По умолчанию любая команда, в том числе скриншот, молча закрывает открытый алерт,
        // и проверить его текст уже нельзя. С IGNORE алерт остаётся, пока тест сам его не закроет
        Configuration.browserCapabilities.setCapability(
                CapabilityType.UNHANDLED_PROMPT_BEHAVIOUR, UnexpectedAlertBehaviour.IGNORE);
    }

    @AfterEach
    public void closeBrowser() {
        StepLogger.log("Закрыть браузер", () -> Selenide.closeWebDriver());
    }

    private static String browserSizeFor(String environment) {
        String size = Config.getProperty("browserSize." + environment);
        if (size == null) {
            throw new IllegalStateException("Неизвестное окружение '" + environment
                    + "': в config.properties нет строки browserSize." + environment);
        }
        return size;
    }
}