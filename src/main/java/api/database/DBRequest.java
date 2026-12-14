package api.database;

import api.dao.BaseDao;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Описание запроса в БД, собранное билдером.
 * <p>
 * Пример:
 * <pre>
 * UserDao user = DBRequest.builder()
 *         .requestType(DBRequest.RequestType.SELECT)
 *         .table(Table.CUSTOMERS)
 *         .where(Condition.equalTo(Columns.Customers.USERNAME, username))
 *         .extractAs(UserDao.class);
 *
 * List&lt;TransactionDao&gt; transactions = DBRequest.builder()
 *         .requestType(DBRequest.RequestType.SELECT)
 *         .table(Table.TRANSACTIONS)
 *         .where(Condition.equalTo(Columns.Transactions.ACCOUNT_ID, accountId))
 *         .orderBy(Columns.ID)
 *         .extractAllAs(TransactionDao.class);
 * </pre>
 * extractAs / extractAllAs завершают цепочку (как build()): собирают SQL
 * и отдают его на выполнение в DBClient.
 */
@Getter
public class DBRequest {

    private final RequestType requestType;
    private final Table table;
    private final List<Condition> conditions;
    private final String orderByColumn;

    public enum RequestType {
        SELECT, INSERT, UPDATE, DELETE
    }

    private DBRequest(RequestType requestType, Table table, List<Condition> conditions, String orderByColumn) {
        this.requestType = Objects.requireNonNull(requestType, "Не указан тип запроса");
        this.table = Objects.requireNonNull(table, "Не указана таблица");
        this.conditions = List.copyOf(conditions);
        this.orderByColumn = orderByColumn;
    }

    public static RequestBuilder builder() {
        return new RequestBuilder();
    }

    // ---------- SQL ----------

    public String toSql() {
        if (requestType != RequestType.SELECT) {
            throw new UnsupportedOperationException("Пока поддерживается только SELECT, передан: " + requestType);
        }

        StringBuilder sql = new StringBuilder("SELECT * FROM ").append(table.getName());

        if (!conditions.isEmpty()) {
            String where = conditions.stream()
                    .map(c -> c.getColumn() + " " + c.getOperator() + " ?")
                    .collect(Collectors.joining(" AND "));
            sql.append(" WHERE ").append(where);
        }
        if (orderByColumn != null) {
            sql.append(" ORDER BY ").append(orderByColumn);
        }
        return sql.toString();
    }

    public List<Object> parameters() {
        return conditions.stream()
                .map(Condition::getValue)
                .toList();
    }

    // ---------- Builder ----------

    public static class RequestBuilder {
        private RequestType requestType;
        private Table table;
        private final List<Condition> conditions = new ArrayList<>();
        private String orderByColumn;

        public RequestBuilder requestType(RequestType requestType) {
            this.requestType = requestType;
            return this;
        }

        public RequestBuilder table(Table table) {
            this.table = table;
            return this;
        }

        // можно вызывать несколько раз: условия объединяются через AND
        public RequestBuilder where(Condition condition) {
            this.conditions.add(condition);
            return this;
        }

        public RequestBuilder orderBy(String column) {
            this.orderByColumn = column;
            return this;
        }

        /**
         * Первая найденная строка или null, если строк нет.
         */
        public <T extends BaseDao> T extractAs(Class<T> daoClass) {
            List<T> rows = extractAllAs(daoClass);
            return rows.isEmpty() ? null : rows.getFirst();
        }

        /**
         * Все найденные строки (пустой список, если строк нет).
         */
        public <T extends BaseDao> List<T> extractAllAs(Class<T> daoClass) {
            DBRequest request = new DBRequest(requestType, table, conditions, orderByColumn);
            return DBClient.select(request.toSql(), request.parameters(), daoClass);
        }
    }
}
