package api.dao;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Одна строка таблицы transactions.
 * type — одно из значений TransactionType (DEPOSIT, TRANSFER_IN, TRANSFER_OUT, WITHDRAW).
 * relatedAccountId — счёт второй стороны перевода (у депозита бэкенд ставит сюда тот же счёт).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class TransactionDao extends BaseDao {
    private Long id;
    private BigDecimal amount;
    private String type;
    private LocalDateTime timestamp;
    private Long accountId;
    private Long relatedAccountId;
}
