package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;
import ui.elements.UserBage;

import java.util.List;

import static com.codeborne.selenide.Selenide.$;

@Getter
public class AdminPanel extends BasePage<AdminPanel> {
    private final SelenideElement adminPanelText = $(Selectors.byText("Admin Panel"));
    private final SelenideElement addUserButton = $(Selectors.byText("Add User"));

    @Override
    public String url() {
        return "/admin";
    }

    public AdminPanel createUser(String username, String password) {
        usernameInput.sendKeys(username);
        passwordInput.sendKeys(password);
        addUserButton.click();
        return this;
    }

    public AdminPanel waitForUserInList(String username) {
        usersList().findBy(Condition.text(username)).shouldBe(Condition.visible);
        return this;
    }

    public List<UserBage> getAllUsers() {
        return generatePageElements(usersList(), UserBage::new);
    }

    private ElementsCollection usersList() {
        return $(Selectors.byText("All Users")).parent().findAll("li");
    }
}