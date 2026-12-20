package common.utils;

import common.helpers.StepLogger;

import java.util.function.Predicate;
import java.util.function.Supplier;

public final class RetryUtils {
    private RetryUtils() {}

    public static <T> T retry(String description,
                              Supplier<T> action,
                              Predicate<T> condition,
                              int maxAttempts,
                              long delayMillis) {
        T result = null;
        Throwable lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                result = StepLogger.log("Попытка " + attempt + ": " + description, () -> action.get());
                if (condition.test(result)) {
                    return result;
                }
            } catch (RuntimeException | AssertionError e) {
                lastError = e;
            }

            if (attempt < maxAttempts) {
                pause(delayMillis);
            }
        }

        throw new RuntimeException("Не дождались: " + description
                + ". Попыток: " + maxAttempts + ", последний результат: " + result, lastError);
    }

    private static void pause(long delayMillis) {
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Retry прерван", e);
        }
    }
}
