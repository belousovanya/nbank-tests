package ui.pages;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.localStorage;
import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;
import static org.assertj.core.api.Assertions.assertThat;

public class LoginPage extends BasePage<LoginPage> {
    private final SelenideElement button = $("button");

    @Override
    public String url() {
        return "/login";
    }

    public LoginPage login(String username, String password) {
        usernameInput.sendKeys(username);
        passwordInput.sendKeys(password);
        button.click();

        return this;
    }

    public LoginPage checkUserIsNotLoggedIn() {
        webdriver().shouldHave(urlContaining(url()));
        assertThat(localStorage().containsItem("authToken"))
                .as("Токен не должен сохраниться в localStorage")
                .isFalse();
        return this;
    }
}
