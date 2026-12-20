package api.requests.steps;

import api.dao.AccountDao;
import api.dao.TransactionDao;
import api.dao.UserDao;
import api.database.Columns;
import api.database.Condition;
import api.database.DBRequest;
import api.database.Table;
import common.helpers.StepLogger;

import java.util.List;

/**
 * Шаги для чтения данных из БД. Внутри спрятан билдер запроса,
 * чтобы в тестах была одна строка вместо цепочки.
 */
public class DataBaseSteps {

    private DataBaseSteps() {
    }

    public static UserDao getUserByUsername(String username) {
        return StepLogger.log("Найти в БД пользователя '" + username + "'", () -> {
            return DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.CUSTOMERS)
                    .where(Condition.equalTo(Columns.Customers.USERNAME, username))
                    .extractAs(UserDao.class);
        });
    }

    public static UserDao getUserById(long id) {
        return StepLogger.log("Найти в БД пользователя с id " + id, () -> {
            return DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.CUSTOMERS)
                    .where(Condition.equalTo(Columns.ID, id))
                    .extractAs(UserDao.class);
        });
    }

    public static AccountDao getAccountByAccountNumber(String accountNumber) {
        return StepLogger.log("Найти в БД счёт " + accountNumber, () -> {
            return DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.ACCOUNTS)
                    .where(Condition.equalTo(Columns.Accounts.ACCOUNT_NUMBER, accountNumber))
                    .extractAs(AccountDao.class);
        });
    }

    public static AccountDao getAccountById(long id) {
        return StepLogger.log("Найти в БД счёт с id " + id, () -> {
            return DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.ACCOUNTS)
                    .where(Condition.equalTo(Columns.ID, id))
                    .extractAs(AccountDao.class);
        });
    }

    public static List<AccountDao> getAccountsByCustomerId(long customerId) {
        return StepLogger.log("Найти в БД счета пользователя с id " + customerId, () -> {
            return DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.ACCOUNTS)
                    .where(Condition.equalTo(Columns.Accounts.CUSTOMER_ID, customerId))
                    .orderBy(Columns.ID)
                    .extractAllAs(AccountDao.class);
        });
    }

    public static List<TransactionDao> getTransactionsByAccountId(long accountId) {
        return StepLogger.log("Найти в БД транзакции по счёту с id " + accountId, () -> {
            return DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.TRANSACTIONS)
                    .where(Condition.equalTo(Columns.Transactions.ACCOUNT_ID, accountId))
                    .orderBy(Columns.ID)
                    .extractAllAs(TransactionDao.class);
        });
    }
}
