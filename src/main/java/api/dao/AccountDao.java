package api.dao;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Одна строка таблицы accounts.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountDao {
    private Long id;
    private String accountNumber;
    private BigDecimal balance;
    private Long customerId;
}
