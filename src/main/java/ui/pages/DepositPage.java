package ui.pages;

import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import common.helpers.StepLogger;

import static com.codeborne.selenide.Selenide.$;

public class DepositPage extends BasePage<DepositPage> {
    private final SelenideElement accountSelector = $(Selectors.byClassName("account-selector"));
    private final SelenideElement amountInput = $(Selectors.byAttribute("placeholder", "Enter amount"));
    private final SelenideElement depositButton = $(Selectors.byText("💵 Deposit"));

    @Override
    public String url() {
        return "/deposit";
    }

    public DepositPage selectAccount(int accountId) {
        return StepLogger.log("Выбрать счёт с id " + accountId, () -> {
            accountSelector.selectOptionByValue(String.valueOf(accountId));
            return this;
        });
    }

    public DepositPage enterAmount(String amount) {
        return StepLogger.log("Ввести сумму '" + amount + "'", () -> {
            amountInput.setValue(amount);
            return this;
        });
    }

    public DepositPage clickDeposit() {
        return StepLogger.log("Нажать кнопку депозита", () -> {
            depositButton.click();
            return this;
        });
    }

    public DepositPage deposit(int accountId, String amount) {
        return StepLogger.log("Внести депозит " + amount + " на счёт с id " + accountId,
                () -> selectAccount(accountId)
                        .enterAmount(amount)
                        .clickDeposit());
    }
}
