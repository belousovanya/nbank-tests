package common.extensions;

import com.codeborne.selenide.logevents.SelenideLogger;
import common.helpers.ScreenshotAllureSelenide;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

public class AllureSelenideExtension implements BeforeEachCallback {
    private static final String LISTENER_NAME = "AllureSelenide";

    @Override
    public void beforeEach(ExtensionContext context) {
        // Selenide хранит слушателей отдельно для каждого потока, поэтому при параллельном запуске
        // регистрируем слушателя перед каждым тестом. Повторная регистрация с тем же именем просто заменяет старого
        SelenideLogger.addListener(LISTENER_NAME, new ScreenshotAllureSelenide()
                .screenshots(true)
                .savePageSource(true));
    }
}
