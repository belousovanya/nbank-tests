package api.database;

import api.configs.Config;
import api.dao.BaseDao;
import common.utils.RetryUtils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Всё, что касается JDBC: подключение к БД, выполнение SQL, чтение результата.
 * DBRequest только описывает запрос и собирает SQL, а выполняет его этот класс.
 */
public final class DBClient {

    private static final String DB_URL = "db.url";
    private static final String DB_USERNAME = "db.username";
    private static final String DB_PASSWORD = "db.password";

    private static final int CONNECTION_ATTEMPTS = 3;
    private static final long CONNECTION_DELAY_MS = 1000;

    private DBClient() {
    }

    public static <T extends BaseDao> List<T> select(String sql, List<Object> parameters, Class<T> daoClass) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // значения подставляем через ?, а не склейкой строки — так нет проблем с кавычками и SQL-инъекциями
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }

            List<T> result = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    result.add(DaoMapper.map(resultSet, daoClass));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка выполнения SQL: " + sql + ", параметры: " + parameters, e);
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
}
