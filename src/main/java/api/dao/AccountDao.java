package api.dao;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Одна строка таблицы accounts.
 * Имена полей — это имена колонок в camelCase: account_number -> accountNumber.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class AccountDao extends BaseDao {
    private Long id;
    private String accountNumber;
    private BigDecimal balance;
    private Long customerId;
}
