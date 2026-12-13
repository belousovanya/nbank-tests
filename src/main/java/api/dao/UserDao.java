package api.dao;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Одна строка таблицы customers.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDao {
    private Long id;
    private String username;
    private String password;
    private String name;
    private String role;
}
