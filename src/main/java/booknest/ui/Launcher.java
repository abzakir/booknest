package booknest.ui;

/**
 * Plain main class for running from an IDE (IntelliJ / Eclipse) without extra VM options:
 * JavaFX needs the Application subclass to be started from another class when it is on the classpath.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        BookNestApp.main(args);
    }
}
