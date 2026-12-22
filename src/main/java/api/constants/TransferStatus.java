package api.constants;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Итог перевода с проверкой на фрод: что банк отвечает пользователю.
 */
@Getter
@AllArgsConstructor
public enum TransferStatus {
    APPROVED("Transfer approved and processed immediately"),
    BLOCKED("Transfer blocked due to fraud detection"),
    MANUAL_REVIEW_REQUIRED("Transfer requires manual review"),
    VERIFICATION_REQUIRED("Additional verification required");

    private final String message;
}
