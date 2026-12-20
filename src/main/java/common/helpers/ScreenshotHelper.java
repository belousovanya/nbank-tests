package common.helpers;

import com.codeborne.selenide.WebDriverRunner;
import io.qameta.allure.Allure;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.UnhandledAlertException;
import org.openqa.selenium.WebDriverException;

import java.io.ByteArrayInputStream;

/**
 * Прикладывает скриншот страницы к текущему шагу Allure.
 * Если снять экран нельзя, пишет в шаг причину: скриншот не должен ронять тест.
 */
public final class ScreenshotHelper {
    private static final String ATTACHMENT_NAME = "Скриншот";
    private static final String NO_SCREENSHOT_NAME = "Скриншот недоступен";

    private ScreenshotHelper() {
    }

    public static void attachScreenshot() {
        // браузер ещё не открыт или уже закрыт
        if (!WebDriverRunner.hasWebDriverStarted()) {
            return;
        }

        try {
            byte[] screenshot = ((TakesScreenshot) WebDriverRunner.getWebDriver()).getScreenshotAs(OutputType.BYTES);
            Allure.addAttachment(ATTACHMENT_NAME, "image/png", new ByteArrayInputStream(screenshot), "png");
        } catch (UnhandledAlertException e) {
            // текст алерта браузер передаёт не всегда
            String alertText = e.getAlertText();
            Allure.addAttachment(NO_SCREENSHOT_NAME, "На странице открыт алерт"
                    + (alertText == null || alertText.isBlank() ? "" : ": " + alertText));
        } catch (WebDriverException e) {
            Allure.addAttachment(NO_SCREENSHOT_NAME, String.valueOf(e.getMessage()));
        }
    }
}
