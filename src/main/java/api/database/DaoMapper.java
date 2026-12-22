package api.database;

import api.dao.BaseDao;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

/**
 * Перекладывает текущую строку ResultSet в DAO через рефлексию.
 * <p>
 * Для каждой колонки ищем у DAO поле с тем же именем в camelCase
 * (account_number -> accountNumber) и кладём туда значение нужного типа.
 * Колонки, для которых в DAO нет поля (например, created_at), пропускаем.
 * Поэтому для нового DAO не нужно писать отдельный метод маппинга —
 * достаточно назвать поля так же, как колонки.
 */
public final class DaoMapper {

    private DaoMapper() {
    }

    public static <T extends BaseDao> T map(ResultSet rs, Class<T> daoClass) throws SQLException {
        T dao = newInstance(daoClass);
        ResultSetMetaData metaData = rs.getMetaData();

        for (int i = 1; i <= metaData.getColumnCount(); i++) {
            String column = metaData.getColumnLabel(i);
            Field field = findField(daoClass, toCamelCase(column));
            if (field == null) {
                continue;
            }
            // JDBC сам приводит значение к типу поля: numeric -> BigDecimal, timestamp -> LocalDateTime и т.д.
            Object value = rs.getObject(i, field.getType());
            setField(dao, field, value);
        }
        return dao;
    }

    static String toCamelCase(String column) {
        StringBuilder result = new StringBuilder();
        boolean upperNext = false;
        for (char c : column.toLowerCase().toCharArray()) {
            if (c == '_') {
                upperNext = true;
            } else if (upperNext) {
                result.append(Character.toUpperCase(c));
                upperNext = false;
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    private static Field findField(Class<?> clazz, String name) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    private static <T> T newInstance(Class<T> clazz) {
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (NoSuchMethodException | InstantiationException
                 | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException("У DAO " + clazz.getSimpleName() + " должен быть конструктор без параметров", e);
        }
    }

    private static void setField(Object target, Field field, Object value) {
        try {
            field.setAccessible(true);
            field.set(target, value);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("Не удалось записать поле " + field.getName(), e);
        }
    }
}
