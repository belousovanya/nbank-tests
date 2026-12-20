package ui.pages;

import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.ex.AlertNotFoundError;
import common.helpers.StepLogger;
import io.qameta.allure.Allure;

import java.time.Duration;

import static com.codeborne.selenide.Selenide.$;

public class TransferPage extends BasePage<TransferPage> {
    private static final Duration TRANSACTIONS_ALERT_TIMEOUT = Duration.ofSeconds(5);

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

    @Override
    public TransferPage open() {
        TransferPage page = super.open();
        closeTransactionsAlert();
        return page;
    }

    // Обход бага: GET /customer/accounts не возвращает поле transactions, фронт на этом падает
    // и при открытии страницы показывает алерт. Если он всплывёт посреди действия с формой, тест упадёт,
    // поэтому закрываем его сразу. Когда баг починят, алерта не будет, и метод можно удалить
    private void closeTransactionsAlert() {
        StepLogger.log("Закрыть алерт о транзакциях, если он появился", () -> {
            try {
                checkAlertMessageAndAccept(BankAlert.UNABLE_TO_FETCH_TRANSACTIONS.getMessage(), TRANSACTIONS_ALERT_TIMEOUT);
            } catch (AlertNotFoundError e) {
                Allure.step("Алерт не появился");
            }
        });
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
