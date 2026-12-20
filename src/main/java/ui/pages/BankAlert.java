package ui.pages;

import lombok.Getter;

@Getter
public enum BankAlert {
    INVALID_CREDENTIALS("Invalid credentials"),

    USER_CREATED_SUCCESSFULLY("✅ User created successfully!"),
    USERNAME_MUST_BE_BETWEEN_3_AND_15_CHARACTERS("Username must be between 3 and 15 characters"),
    NEW_ACCOUNT_CREATED("✅ New Account Created! Account Number: "),

    NAME_UPDATED_SUCCESSFULLY("✅ Name updated successfully!"),
    NAME_MUST_CONTAIN_TWO_WORDS("Name must contain two words with letters only"),
    PLEASE_ENTER_VALID_NAME("❌ Please enter a valid name"),
    NEW_NAME_IS_SAME_AS_CURRENT("New name is the same as the current one"),

    DEPOSIT_SUCCESSFULLY("✅ Successfully deposited $%s to account %s"),
    DEPOSIT_MORE_THAN_MAX("❌ Please deposit less or equal to 5000$"),
    PLEASE_ENTER_VALID_AMOUNT("❌ Please enter a valid amount"),
    PLEASE_SELECT_AN_ACCOUNT("❌ Please select an account"),

    UNABLE_TO_FETCH_TRANSACTIONS("❌ Unable to fetch transactions. Please try again."),
    TRANSFER_SUCCESSFULLY("Successfully transferred $%s to account %s"),
    TRANSFER_INSUFFICIENT_FUNDS("❌ Error: Invalid transfer: insufficient funds or invalid accounts"),
    PLEASE_FILL_ALL_FIELDS_AND_CONFIRM("Please fill all fields and confirm."),
    USER_NOT_FOUND_BY_ACCOUNT("No user found with this account number."),
    RECIPIENT_NAME_DOES_NOT_MATCH("The recipient name does not match the registered name.");

    private final String message;

    BankAlert(String message) {
        this.message = message;
    }

    public String format(Object... arg) {
        return String.format(message, arg);
    }
}