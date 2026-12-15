package common.extensions;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class TimingExtension implements BeforeTestExecutionCallback, AfterTestExecutionCallback {
    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(TimingExtension.class);
    private static final String START_TIME = "startTime";
    private static final Path TIMINGS_FILE = Path.of("target", "test-timings.csv");

    static {
        try {
            Files.createDirectories(TIMINGS_FILE.getParent());
            Files.writeString(TIMINGS_FILE, "thread;test;startMs;endMs;durationMs" + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось создать " + TIMINGS_FILE, e);
        }
    }

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        context.getStore(NAMESPACE).put(START_TIME, System.currentTimeMillis());
        System.out.println("Thread " + Thread.currentThread().getName() + ": Test started " + testName(context));
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        long endTime = System.currentTimeMillis();
        long startTime = context.getStore(NAMESPACE).get(START_TIME, Long.class);
        long testDuration = endTime - startTime;
        String threadName = Thread.currentThread().getName();
        String testName = testName(context);

        System.out.println("Thread " + threadName + ": Test finished " + testName + ", test duration " + testDuration + " ms");
        writeLine(threadName + ";" + testName.replace(";", ",") + ";" + startTime + ";" + endTime + ";" + testDuration);
    }

    private static String testName(ExtensionContext context) {
        String method = context.getRequiredTestMethod().getName();
        String displayName = context.getDisplayName();
        String name = context.getRequiredTestClass().getName() + "." + method;
        return displayName.startsWith(method) ? name : name + " " + displayName;
    }

    private static synchronized void writeLine(String line) {
        try {
            Files.writeString(TIMINGS_FILE, line + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("Не удалось записать время теста в " + TIMINGS_FILE + ": " + e.getMessage());
        }
    }
}