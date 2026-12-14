package ui.elements;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

@Getter
public class UserBage extends BaseElement {
    private final String username;
    private final String role;

    public UserBage(SelenideElement element) {
        super(element);
        String[] parts = element.getText().split("\n");
        username = parts[0];
        role = parts[1];
    }
}
