package ui.elements;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

/**
 * Один пользователь из списка "All Users" в админке:
 * <li>username <span class="badge">ROLE</span></li>
 */
@Getter
public class UserBage extends BaseElement {
    private final String username;
    private final String role;

    public UserBage(SelenideElement element) {
        super(element);
        // имя лежит в <li> просто текстом, без своего тега: берём только собственный текст элемента, без текста дочерних
        username = element.getOwnText().trim();
        // роль лежит в отдельном бейдже внутри элемента
        role = find(".badge").getText().trim();
    }
}
