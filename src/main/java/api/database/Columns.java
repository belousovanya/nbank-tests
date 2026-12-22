package api.database;

/**
 * Имена колонок таблиц — чтобы в шагах и тестах не было «магических строк».
 */
public final class Columns {

    private Columns() {
    }

    public static final String ID = "id";

    public static final class Customers {
        public static final String USERNAME = "username";
        public static final String PASSWORD = "password";
        public static final String NAME = "name";
        public static final String ROLE = "role";

        private Customers() {
        }
    }

    public static final class Accounts {
        public static final String ACCOUNT_NUMBER = "account_number";
        public static final String BALANCE = "balance";
        public static final String CUSTOMER_ID = "customer_id";

        private Accounts() {
        }
    }

    public static final class Transactions {
        public static final String AMOUNT = "amount";
        public static final String TYPE = "type";
        public static final String TIMESTAMP = "timestamp";
        public static final String ACCOUNT_ID = "account_id";
        public static final String RELATED_ACCOUNT_ID = "related_account_id";

        private Transactions() {
        }
    }
}
