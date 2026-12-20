package api.dao;

/**
 * Допустимые значения колонки transactions.type (см. CHECK в init-скрипте).
 */
public enum TransactionType {
    DEPOSIT,
    WITHDRAW,
    TRANSFER_IN,
    TRANSFER_OUT
}
