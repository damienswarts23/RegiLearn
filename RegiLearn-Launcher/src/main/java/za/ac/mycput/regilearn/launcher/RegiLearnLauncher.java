package za.ac.mycput.regilearn.launcher;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import za.ac.mycput.studentregistrationsystembackend.Config.AdminBootstrapCredentials;
import za.ac.mycput.studentregistrationsystem.frontend.StudentRegistrationSystemFrontend;

public final class RegiLearnLauncher {
    private static ConfigurableApplicationContext backend;
    private static FileChannel lockChannel;
    private static FileLock instanceLock;
    private static volatile String startupStage = "process launch";
    private static volatile boolean frontendStarted;
    private static volatile boolean frontendWindowOpened;

    private RegiLearnLauncher() {}

    public static void main(String[] args) {
        try {
            log("Startup sequence entered.");
            startupStage = "checking the Windows graphics environment";
            boolean initiallyHeadless = GraphicsEnvironment.isHeadless();
            log("Graphics environment check before Spring Boot: headless=" + initiallyHeadless);
            if (initiallyHeadless) {
                throw new IllegalStateException("A graphical Windows desktop is not available to this process.");
            }

            startupStage = "preparing per-user application directories and instance lock";
            Path local = Path.of(System.getenv().getOrDefault("LOCALAPPDATA", System.getProperty("user.home")));
            Path appData = local.resolve("RegiLearn").toAbsolutePath().normalize();
            Path dataDir = appData.resolve("data").toAbsolutePath().normalize();
            Path logDir = Path.of(System.getProperty("regilearn.log-dir", appData.resolve("logs").toString()));
            Files.createDirectories(appData);
            Files.createDirectories(dataDir);
            Files.createDirectories(logDir);
            lockChannel = FileChannel.open(appData.resolve("regilearn.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            instanceLock = lockChannel.tryLock();
            if (instanceLock == null) throw new IllegalStateException("RegiLearn is already running.");

            System.setProperty("srs.api.url", "http://127.0.0.1:8080/api");
            System.setProperty("regilearn.data-dir", dataDir.toString());
            String h2Url = "jdbc:h2:file:" + dataDir.resolve("regilearn").toString().replace('\\', '/')
                    + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH";
            // JVM system properties outrank application-desktop.properties so the packaged
            // database location cannot fall through to user.home or an install-relative path.
            System.setProperty("spring.datasource.url", h2Url);
            log("Packaged H2 database URL: " + h2Url);
            int port = Integer.getInteger("regilearn.port", 8080);
            System.setProperty("server.address", "127.0.0.1");
            System.setProperty("server.port", Integer.toString(port));
            startupStage = "loading the Spring Boot application class";
            Class<?> backendSource = Class.forName(
                    "za.ac.mycput.studentregistrationsystembackend.StudentRegistrationSystemBackendApplication");
            SpringApplication app = new SpringApplication(backendSource);
            app.setWebApplicationType(org.springframework.boot.WebApplicationType.SERVLET);
            app.setHeadless(false);
            app.setAdditionalProfiles("desktop");
            app.setDefaultProperties(java.util.Map.of("logging.file.name", logDir.resolve("regilearn.log").toString(),
                    "server.address", "127.0.0.1", "server.port", Integer.toString(port),
                    "spring.main.headless", "false"));
            startupStage = "starting Spring Boot with headless=false and the desktop profile";
            log("Starting Spring Boot (headless=false, profile=desktop, address=127.0.0.1, port=" + port + ").");
            backend = app.run();
            log("Spring Boot application context started.");
            Runtime.getRuntime().addShutdownHook(new Thread(RegiLearnLauncher::closeBackend, "regilearn-shutdown"));
            startupStage = "waiting for the local backend to become ready";
            awaitBackend(Duration.ofSeconds(45), port);
            log("Backend is ready at http://127.0.0.1:" + port + ".");
            if (Boolean.getBoolean("regilearn.backend-only")) return;
            startupStage = "verifying graphics availability after Spring Boot startup";
            boolean headlessAfterBackendStart = GraphicsEnvironment.isHeadless();
            log("Graphics environment check after Spring Boot startup: headless=" + headlessAfterBackendStart);
            if (headlessAfterBackendStart) throw new IllegalStateException("A graphical Windows desktop is required to open RegiLearn.");
            java.awt.Toolkit.getDefaultToolkit().getSystemEventQueue().push(new java.awt.EventQueue() {
                @Override protected void dispatchEvent(java.awt.AWTEvent event) {
                    super.dispatchEvent(event);
                    if (event instanceof java.awt.event.WindowEvent opened
                            && opened.getID() == java.awt.event.WindowEvent.WINDOW_OPENED
                            && frontendStarted) frontendWindowOpened = true;
                    if (event instanceof java.awt.event.WindowEvent we
                            && we.getID() == java.awt.event.WindowEvent.WINDOW_CLOSED
                            && frontendStarted
                            && frontendWindowOpened
                            && !anyWindowVisible()) closeBackend();
                }
            });
            startupStage = "presenting one-time administrator setup credentials if this is a fresh desktop database";
            var pendingAdminCredentials = AdminBootstrapCredentials.take();
            if (pendingAdminCredentials.isPresent()) {
                log("Presenting first-run administrator credentials in the RegiLearn setup dialog.");
                var credentials = pendingAdminCredentials.get();
                SwingUtilities.invokeAndWait(() -> AdminBootstrapDialog.show(credentials));
            }
            startupStage = "launching the existing Swing frontend";
            log("Calling StudentRegistrationSystemFrontend.main.");
            frontendStarted = true;
            StudentRegistrationSystemFrontend.main(new String[0]);
        } catch (Throwable e) {
            System.err.println("RegiLearn startup failed during stage: " + startupStage);
            e.printStackTrace(System.err);
            closeBackend();
            showError(messageFor(e));
            System.exit(1);
        }
    }

    private static void log(String message) {
        System.out.println("[RegiLearn] " + message);
    }

    private static boolean anyWindowVisible() {
        for (java.awt.Window w : java.awt.Window.getWindows()) if (w.isDisplayable() && w.isVisible()) return true;
        return false;
    }

    private static void awaitBackend(Duration timeout, int port) throws Exception {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (backend == null || !backend.isActive()) throw new IllegalStateException("Backend stopped during startup.");
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress("127.0.0.1", port), 500);
                return;
            } catch (IOException ignored) { Thread.sleep(250); }
        }
        throw new IllegalStateException("Backend did not become ready at 127.0.0.1:" + port + " within 45 seconds.");
    }

    private static String messageFor(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            String m = t.getMessage();
            if (m != null && (m.contains("Address already in use") || m.contains("address already in use") || m.contains("BindException")))
                return "RegiLearn could not start because local port 8080 is already in use. Close the other application using that port and try again.";
        }
        String m = e.getMessage();
        return "RegiLearn could not start its local backend.\n\n" + (m == null ? e.getClass().getSimpleName() : m);
    }

    private static synchronized void closeBackend() {
        if (backend != null) {
            log("Closing the Spring Boot application context.");
            backend.close();
            backend = null;
            log("Spring Boot application context closed.");
        }
        try { if (instanceLock != null && instanceLock.isValid()) instanceLock.release(); } catch (IOException ignored) {}
        try { if (lockChannel != null && lockChannel.isOpen()) lockChannel.close(); } catch (IOException ignored) {}
    }

    private static void showError(String text) {
        if (!GraphicsEnvironment.isHeadless()) SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, text, "RegiLearn startup error", JOptionPane.ERROR_MESSAGE));
        System.err.println(text);
    }
}
