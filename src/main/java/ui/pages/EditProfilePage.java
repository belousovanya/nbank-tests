package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import org.openqa.selenium.Keys;

import static com.codeborne.selenide.Selenide.$;

public class EditProfilePage extends BasePage<EditProfilePage> {
    private final SelenideElement nameInput = $(Selectors.byAttribute("placeholder", "Enter new name"));
    private final SelenideElement saveChangesButton = $(Selectors.byText("💾 Save Changes"));

    @Override
    public String url() {
        return "/edit-profile";
    }

    public EditProfilePage checkCurrentName(String name) {
        nameInput.shouldHave(Condition.value(name));
        return this;
    }

    public EditProfilePage changeName(String newName) {
        nameInput.setValue(newName);
        return this;
    }

    public EditProfilePage saveChanges() {
        saveChangesButton.click();
        return this;
    }

    public EditProfilePage clearName() {
        nameInput.sendKeys(
                Keys.chord(Keys.CONTROL, "a"),
                Keys.BACK_SPACE
        );

        nameInput.shouldHave(Condition.exactValue(""));
        return this;
    }

    public UserDashboard goToUserDashboard() {
        return new UserDashboard().open();
    }
}
