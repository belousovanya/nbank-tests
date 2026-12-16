package api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DepositResponse extends BaseModel {
    private int id;
    private String accountNumber;
    private BigDecimal balance;
    private BigDecimal depositAmount;
    private long transactionId;
}
