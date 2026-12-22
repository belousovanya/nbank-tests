package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import common.helpers.StepLogger;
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
        return StepLogger.log("Проверить, что в поле указано имя '" + name + "'", () -> {
            nameInput.shouldHave(Condition.value(name));
            return this;
        });
    }

    public EditProfilePage changeName(String newName) {
        return StepLogger.log("Ввести новое имя '" + newName + "'", () -> {
            nameInput.setValue(newName);
            return this;
        });
    }

    public EditProfilePage saveChanges() {
        return StepLogger.log("Сохранить изменения", () -> {
            saveChangesButton.click();
            return this;
        });
    }

    public EditProfilePage clearName() {
        return StepLogger.log("Очистить поле имени", () -> {
            String currentValue = nameInput.getValue();

            nameInput.sendKeys(Keys.END);
            nameInput.sendKeys(Keys.BACK_SPACE.toString().repeat(currentValue.length()));

            nameInput.shouldHave(Condition.exactValue(""));
            return this;
        });
    }

    public UserDashboard goToUserDashboard() {
        return new UserDashboard().open();
    }
}
