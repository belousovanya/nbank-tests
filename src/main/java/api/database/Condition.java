package api.database;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Любое условие WHERE описывается тремя параметрами: колонка, оператор, значение.
 * Пример: WHERE username = 'alex' -> column = "username", operator = "=", value = "alex".
 */
@Getter
@AllArgsConstructor
public class Condition {
    private final String column;
    private final Object value;
    private final String operator;

    public static Condition equalTo(String column, Object value) {
        return new Condition(column, value, "=");
    }

    public static Condition notEqualTo(String column, Object value) {
        return new Condition(column, value, "!=");
    }

    public static Condition like(String column, String pattern) {
        return new Condition(column, pattern, "LIKE");
    }
}
