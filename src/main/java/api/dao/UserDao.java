package api.dao;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Одна строка таблицы customers.
 * Имена полей — это имена колонок в camelCase: так их находит DaoMapper.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class UserDao extends BaseDao {
    private Long id;
    private String username;
    @ToString.Exclude
    private String password;
    private String name;
    private String role;
}
