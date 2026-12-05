package booknest.db;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Starts the project's own MySQL server when nothing is listening yet, so the app connects
 * by itself every time it is run. Used only when db.properties names the server folder
 * (db.server.home, which holds bin/mysqld.exe) and the database URL points at this computer.
 * When a normal MySQL service is already running, nothing is started.
 * The server keeps running after the app closes, so MySQL Workbench can still connect.
 */
final class LocalDatabaseServer {

    private static final Pattern URL = Pattern.compile("jdbc:mysql://([^:/?]+)(?::(\\d+))?.*");
    private static final int START_TIMEOUT_MS = 30_000;

    private LocalDatabaseServer() {
    }

    /** @return true when the database port is accepting connections (already, or after starting the server) */
    static boolean ensureRunning(Properties props, String url) {
        String home = props.getProperty("db.server.home", "").trim();
        if (home.isEmpty()) {
            return false;
        }
        Matcher m = URL.matcher(url);
        if (!m.matches() || !isThisComputer(m.group(1))) {
            return false;
        }
        int port = m.group(2) == null ? 3306 : Integer.parseInt(m.group(2));
        if (isListening(port)) {
            return true;
        }
        Path exe = Path.of(home, "bin", "mysqld.exe");
        if (!Files.exists(exe)) {
            exe = Path.of(home, "bin", "mysqld");
            if (!Files.exists(exe)) {
                return false;
            }
        }
        List<String> command = new ArrayList<>();
        command.add(exe.toString());
        String config = props.getProperty("db.server.config", "").trim();
        if (!config.isEmpty()) {
            command.add("--defaults-file=" + config);
        }
        try {
            new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)   // the server writes its own log (my.ini)
                    .start();
        } catch (IOException e) {
            return false;
        }
        long deadline = System.currentTimeMillis() + START_TIMEOUT_MS;
        while (System.currentTimeMillis() < deadline) {
            if (isListening(port)) {
                return true;
            }
            pause(300);
        }
        return false;
    }

    static boolean isListening(int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress("127.0.0.1", port), 300);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean isThisComputer(String host) {
        return host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1") || host.equals("::1");
    }

    static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
