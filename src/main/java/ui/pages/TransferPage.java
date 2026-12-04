package ui.pages;

import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Selenide.$;

public class TransferPage extends BasePage<TransferPage> {
    private final SelenideElement accountSelector = $(Selectors.byClassName("account-selector"));
    private final SelenideElement recipientNameInput = $(Selectors.byAttribute("placeholder", "Enter recipient name"));
    private final SelenideElement recipientAccountInput = $(Selectors.byAttribute("placeholder", "Enter recipient account number"));
    private final SelenideElement amountInput = $(Selectors.byAttribute("placeholder", "Enter amount"));
    private final SelenideElement confirmCheck = $("#confirmCheck");
    private final SelenideElement sendTransferButton = $(Selectors.byText("🚀 Send Transfer"));

    @Override
    public String url() {
        return "/transfer";
    }

    public TransferPage selectSenderAccount(int accountId) {
        accountSelector.selectOptionByValue(String.valueOf(accountId));
        return this;
    }

    public TransferPage enterRecipientName(String name) {
        recipientNameInput.setValue(name);
        return this;
    }

    public TransferPage enterRecipientAccountNumber(String accountNumber) {
        recipientAccountInput.setValue(accountNumber);
        return this;
    }

    public TransferPage enterAmount(String amount) {
        amountInput.setValue(amount);
        return this;
    }

    public TransferPage confirmTransfer() {
        confirmCheck.click();
        return this;
    }

    public TransferPage sendTransfer() {
        sendTransferButton.click();
        return this;
    }
}
