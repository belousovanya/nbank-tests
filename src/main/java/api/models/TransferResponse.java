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
public class TransferResponse extends BaseModel {
    private long senderAccountId;
    private long receiverAccountId;
    private BigDecimal amount;
    private String message;

    // заполняются только в ответе на перевод с проверкой на фрод
    private Long transactionId;
    private String status;
    private Double fraudRiskScore;
    private String fraudReason;
    private Boolean requiresManualReview;
    private Boolean requiresVerification;
}
