package api.database;

import api.configs.Config;
import api.dao.AccountDao;
import api.dao.UserDao;
import common.utils.RetryUtils;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Запрос в базу данных, собранный билдером.
 * <p>
 * Пример использования:
 * <pre>
 * UserDao user = DBRequest.builder()
 *         .requestType(DBRequest.RequestType.SELECT)
 *         .table(Table.CUSTOMERS)
 *         .where(Condition.equalTo("username", username))
 *         .extractAs(UserDao.class);
 * </pre>
 * extractAs — аналог build(): завершает цепочку, собирает SQL, выполняет его через JDBC
 * и мапит первую найденную строку в DAO. Если строк нет — возвращает null.
 */
@Getter
@AllArgsConstructor(access = lombok.AccessLevel.PRIVATE)
public class DBRequest {

    private static final String DB_URL = "db.url";
    private static final String DB_USERNAME = "db.username";
    private static final String DB_PASSWORD = "db.password";

    private static final int CONNECTION_ATTEMPTS = 3;
    private static final long CONNECTION_DELAY_MS = 1000;

    private final RequestType requestType;
    private final Table table;
    private final List<Condition> conditions;
    private final Class<?> extractAsClass;

    public enum RequestType {
        SELECT, INSERT, UPDATE, DELETE
    }

    public static RequestBuilder builder() {
        return new RequestBuilder();
    }

    // ---------- Builder ----------

    public static class RequestBuilder {
        private RequestType requestType;
        private Table table;
        private final List<Condition> conditions = new ArrayList<>();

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

        // аналог build(): собираем DBRequest из накопленных параметров и сразу выполняем
        public <T> T extractAs(Class<T> clazz) {
            DBRequest request = new DBRequest(requestType, table, List.copyOf(conditions), clazz);
            return request.execute(clazz);
        }
    }

    // ---------- SQL ----------

    private String buildSql() {
        if (requestType != RequestType.SELECT) {
            throw new UnsupportedOperationException("Пока поддерживается только SELECT, передан: " + requestType);
        }
        Objects.requireNonNull(table, "Не указана таблица");

        StringBuilder sql = new StringBuilder("SELECT * FROM ").append(table.getName());

        if (!conditions.isEmpty()) {
            String where = conditions.stream()
                    .map(c -> c.getColumn() + " " + c.getOperator() + " ?")
                    .collect(Collectors.joining(" AND "));
            sql.append(" WHERE ").append(where);
        }
        return sql.toString();
    }

    // ---------- Выполнение через JDBC ----------

    private <T> T execute(Class<T> clazz) {
        String sql = buildSql();

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // значения подставляем через ?, а не склейкой строки, — так нет проблем с кавычками и SQL-инъекциями
            for (int i = 0; i < conditions.size(); i++) {
                statement.setObject(i + 1, conditions.get(i).getValue());
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                return mapRow(resultSet, clazz);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка выполнения SQL: " + sql, e);
        }
    }

    private static Connection connect() {
        return RetryUtils.retry(
                "подключение к БД " + Config.getProperty(DB_URL),
                () -> {
                    try {
                        return DriverManager.getConnection(
                                Config.getProperty(DB_URL),
                                Config.getProperty(DB_USERNAME),
                                Config.getProperty(DB_PASSWORD));
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                },
                Objects::nonNull,
                CONNECTION_ATTEMPTS,
                CONNECTION_DELAY_MS
        );
    }

    // ---------- Маппинг строки в DAO ----------
    // Сейчас маппинг завязан на конкретный класс. Улучшение (ДЗ из урока):
    // сделать его через рефлексию — искать у DAO поле с тем же именем, что и колонка.

    @SuppressWarnings("unchecked")
    private static <T> T mapRow(ResultSet rs, Class<T> clazz) throws SQLException {
        if (clazz == UserDao.class) {
            return (T) mapToUserDao(rs);
        }
        if (clazz == AccountDao.class) {
            return (T) mapToAccountDao(rs);
        }
        throw new UnsupportedOperationException("Нет маппинга для класса " + clazz.getSimpleName());
    }

    private static UserDao mapToUserDao(ResultSet rs) throws SQLException {
        return UserDao.builder()
                .id(rs.getLong("id"))
                .username(rs.getString("username"))
                .password(rs.getString("password"))
                .name(rs.getString("name"))
                .role(rs.getString("role"))
                .build();
    }

    private static AccountDao mapToAccountDao(ResultSet rs) throws SQLException {
        return AccountDao.builder()
                .id(rs.getLong("id"))
                .accountNumber(rs.getString("account_number"))
                .balance(rs.getBigDecimal("balance"))
                .customerId(rs.getLong("customer_id"))
                .build();
    }
}
