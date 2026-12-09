package service;

import java.io.IOException;
import java.util.Scanner;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class ConsoleInput {

    private static final String END_OF_INPUT = new String("END_OF_INPUT");

    private final Scanner scanner;
    private final BlockingQueue<String> lines = new LinkedBlockingQueue<>();
    private volatile boolean closed;
    private volatile IOException inputError;

    public ConsoleInput(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner no puede ser nulo.");
        }
        this.scanner = scanner;
        Thread reader = new Thread(this::pumpInput, "console-input-reader");
        reader.setDaemon(true);
        reader.start();
    }

    public String readLine() {
        try {
            while (true) {
                if (closed && lines.isEmpty()) return endOfInput();
                String line = lines.take();
                if (line == END_OF_INPUT) return endOfInput();
                return line;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    public String readLine(long timeout, TimeUnit unit) {
        try {
            String line = lines.poll(timeout, unit);
            if (line == null || line == END_OF_INPUT) return endOfInput();
            return line;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    public boolean isClosed() {
        return closed && lines.isEmpty();
    }

    private void pumpInput() {
        try {
            while (scanner.hasNextLine()) {
                lines.put(scanner.nextLine());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            inputError = scanner.ioException();
            closed = true;
            lines.offer(END_OF_INPUT);
        }
    }

    private String endOfInput() {
        if (inputError != null) {
            throw new IllegalStateException("Error al leer la entrada de consola.", inputError);
        }
        return null;
    }
}
