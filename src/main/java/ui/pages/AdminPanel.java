package ui.pages;

import api.configs.Config;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.SetValueOptions;
import common.helpers.StepLogger;
import common.utils.RetryUtils;
import lombok.Getter;
import ui.elements.UserBage;

import java.util.List;
import java.util.Objects;

import static com.codeborne.selenide.Selenide.$;

@Getter
public class AdminPanel extends BasePage<AdminPanel> {
    private static final int RETRY_ATTEMPTS = Integer.parseInt(Config.getProperty("uiRetryAttempts"));
    private static final long RETRY_DELAY_MS = Long.parseLong(Config.getProperty("uiRetryDelayMs"));

    private final SelenideElement adminPanelText = $(Selectors.byText("Admin Panel"));
    private final SelenideElement addUserButton = $(Selectors.byText("Add User"));

    @Override
    public String url() {
        return "/admin";
    }

    public AdminPanel createUser(String username, String password) {
        return StepLogger.log("Создать пользователя '" + username + "' в админке", () -> {
            usernameInput.sendKeys(username);
            passwordInput.setValue(SetValueOptions.withText(password).sensitive());
            addUserButton.click();
            return this;
        });
    }

    public UserBage findUserByUsername(String username) {
        SelenideElement userItem = userItem(username);
        return userItem.exists() ? new UserBage(userItem) : null;
    }

    public UserBage waitForUserByUsername(String username) {
        return RetryUtils.retry(
                "пользователь '" + username + "' появился в списке All Users",
                () -> findUserByUsername(username),
                Objects::nonNull,
                RETRY_ATTEMPTS,
                RETRY_DELAY_MS);
    }

    public List<UserBage> getAllUsers() {
        return StepLogger.log("Получить всех пользователей из списка All Users",
                () -> generatePageElements(usersList(), UserBage::new));
    }

    private SelenideElement userItem(String username) {
        return $(Selectors.byText("All Users")).parent()
                .$(Selectors.byXpath("./li[normalize-space(text())='" + username + "']"));
    }

    private ElementsCollection usersList() {
        return $(Selectors.byText("All Users")).parent().findAll("li");
    }
}