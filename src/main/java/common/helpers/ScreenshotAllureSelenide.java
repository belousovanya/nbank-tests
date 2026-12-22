package common.helpers;

import com.codeborne.selenide.logevents.LogEvent;
import io.qameta.allure.selenide.AllureSelenide;

/**
 * AllureSelenide сам делает скриншот, только когда шаг упал.
 * Здесь добавляем скриншот и к каждому успешному шагу.
 */
public class ScreenshotAllureSelenide extends AllureSelenide {
    @Override
    public void afterEvent(LogEvent event) {
        // до super: он закрывает шаг, и приложить к нему что-то уже нельзя
        if (event.getStatus() == LogEvent.EventStatus.PASS) {
            ScreenshotHelper.attachScreenshot();
        }
        super.afterEvent(event);
    }
}
