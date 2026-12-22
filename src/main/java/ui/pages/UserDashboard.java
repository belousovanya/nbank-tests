package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import common.helpers.StepLogger;
import lombok.Getter;

import static com.codeborne.selenide.Selenide.$;

@Getter
public class UserDashboard extends BasePage<UserDashboard> {
    private final SelenideElement welcomeText = $(Selectors.byClassName("welcome-text"));
    private final SelenideElement createNewAccount = $(Selectors.byText("➕ Create New Account"));

    @Override
    public String url() {
        return "/dashboard";
    }

    public UserDashboard createNewAccount() {
        return StepLogger.log("Нажать кнопку создания счёта", () -> {
            createNewAccount.click();
            return this;
        });
    }

    public UserDashboard checkWelcomeText(String name) {
        return StepLogger.log("Проверить приветствие для '" + name + "'", () -> {
            welcomeText.shouldHave(Condition.text("Welcome, " + name + "!"));
            return this;
        });
    }
}