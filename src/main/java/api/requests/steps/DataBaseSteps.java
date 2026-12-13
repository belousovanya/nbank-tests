package api.requests.steps;

import api.dao.AccountDao;
import api.dao.UserDao;
import api.database.Condition;
import api.database.DBRequest;
import api.database.Table;

/**
 * Шаги для чтения данных из БД. Внутри спрятан билдер запроса,
 * чтобы в тестах была одна строка вместо цепочки.
 */
public class DataBaseSteps {

    private DataBaseSteps() {
    }

    public static UserDao getUserByUsername(String username) {
        return DBRequest.builder()
                .requestType(DBRequest.RequestType.SELECT)
                .table(Table.CUSTOMERS)
                .where(Condition.equalTo("username", username))
                .extractAs(UserDao.class);
    }

    public static UserDao getUserById(long id) {
        return DBRequest.builder()
                .requestType(DBRequest.RequestType.SELECT)
                .table(Table.CUSTOMERS)
                .where(Condition.equalTo("id", id))
                .extractAs(UserDao.class);
    }

    public static AccountDao getAccountByAccountNumber(String accountNumber) {
        return DBRequest.builder()
                .requestType(DBRequest.RequestType.SELECT)
                .table(Table.ACCOUNTS)
                .where(Condition.equalTo("account_number", accountNumber))
                .extractAs(AccountDao.class);
    }

    public static AccountDao getAccountById(long id) {
        return DBRequest.builder()
                .requestType(DBRequest.RequestType.SELECT)
                .table(Table.ACCOUNTS)
                .where(Condition.equalTo("id", id))
                .extractAs(AccountDao.class);
    }
}
