package za.ac.mycput.studentregistrationsystembackend;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import za.ac.mycput.studentregistrationsystembackend.Config.AdminBootstrapCredentials;
import za.ac.mycput.studentregistrationsystembackend.Repository.AppUserRepository;

class DesktopProfileSmokeTest {
    @Test void freshH2SupportsAdminApplicantPhotoAndPersistentSchema() throws Exception {
        Path root = Files.createTempDirectory("regilearn-h2-smoke-");
        String previousDataDir = System.getProperty("regilearn.data-dir");
        String previousDatasourceUrl = System.getProperty("spring.datasource.url");
        System.setProperty("regilearn.data-dir", root.toString());
        String url = "jdbc:h2:file:" + root.resolve("db").toString().replace('\\', '/') + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH";
        System.setProperty("spring.datasource.url", url);
        SpringApplication app = new SpringApplication(StudentRegistrationSystemBackendApplication.class);
        // The direct SpringApplication smoke test must mirror the integrated launcher,
        // which explicitly activates the packaged desktop profile.
        app.setAdditionalProfiles("desktop");
        app.setDefaultProperties(java.util.Map.of(
                "spring.profiles.active", "desktop", "spring.datasource.url", url,
                "server.address", "127.0.0.1", "server.port", "0", "logging.level.root", "WARN"));
        ConfigurableApplicationContext context = app.run();
        String adminUsername;
        String adminPassword;
        String storedPasswordHash;
        try {
            var bootstrap = AdminBootstrapCredentials.take().orElseThrow();
            adminUsername = bootstrap.username();
            char[] passwordChars = bootstrap.password();
            adminPassword = new String(passwordChars);
            java.util.Arrays.fill(passwordChars, '\0');
            bootstrap.close();
            AppUserRepository users = context.getBean(AppUserRepository.class);
            assertEquals(url, context.getEnvironment().getProperty("spring.datasource.url"),
                    "the test must use only its explicitly isolated H2 URL");
            storedPasswordHash = users.findByUsernameIgnoreCase(adminUsername).orElseThrow().getPassword();
            int port = context.getEnvironment().getProperty("local.server.port", Integer.class);
            CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
            HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();
            URI base = URI.create("http://127.0.0.1:" + port);
            HttpResponse<String> token = client.send(HttpRequest.newBuilder(base.resolve("/api/auth/csrf")).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, token.statusCode());
            HttpResponse<String> login = client.send(HttpRequest.newBuilder(base.resolve("/api/auth/login"))
                    .header("X-CSRF-TOKEN", token.body()).header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("username=" + URLEncoder.encode(adminUsername, StandardCharsets.UTF_8)
                            + "&password=" + URLEncoder.encode(adminPassword, StandardCharsets.UTF_8))).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(204, login.statusCode());
            HttpResponse<String> profile = client.send(HttpRequest.newBuilder(base.resolve("/api/auth/me")).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, profile.statusCode());
            assertTrue(profile.body().contains("ADMIN"));
            HttpResponse<String> rotatedToken = client.send(HttpRequest.newBuilder(base.resolve("/api/auth/csrf")).GET().build(), HttpResponse.BodyHandlers.ofString());

            BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(image, "png", bytes);
            HttpResponse<String> photo = client.send(HttpRequest.newBuilder(base.resolve("/api/auth/photo"))
                    .header("X-CSRF-TOKEN", rotatedToken.body()).header("Content-Type", "application/octet-stream")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bytes.toByteArray())).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, photo.statusCode(), "photo endpoint: " + photo.body());
            HttpResponse<String> departments = client.send(HttpRequest.newBuilder(base.resolve("/api/departments/department-list")).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, departments.statusCode());

            CookieManager applicantCookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
            HttpClient applicantClient = HttpClient.newBuilder().cookieHandler(applicantCookies).build();
            HttpResponse<String> applicantToken = applicantClient.send(HttpRequest.newBuilder(base.resolve("/api/auth/csrf")).GET().build(), HttpResponse.BodyHandlers.ofString());
            String applicant = "{\"personId\":0,\"firstName\":\"H2\",\"lastName\":\"Smoke\",\"dateOfBirth\":\"2000-01-01\",\"gender\":\"OTHER\",\"race\":\"OTHER\",\"address\":{\"addressId\":0,\"street\":\"Test\",\"suburb\":\"Test\",\"city\":\"Cape Town\",\"postalCode\":\"8000\",\"province\":\"Western Cape\"},\"contactDetails\":{\"contactId\":0,\"email\":\"smoke@example.test\",\"phoneNumber\":\"000\"},\"applicantId\":0}";
            HttpResponse<String> created = applicantClient.send(HttpRequest.newBuilder(base.resolve("/api/applicants"))
                    .header("X-CSRF-TOKEN", applicantToken.body()).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(applicant)).build(), HttpResponse.BodyHandlers.ofString());
            assertTrue(created.statusCode() >= 200 && created.statusCode() < 300, "applicant status=" + created.statusCode() + " body=" + created.body());
            context.close();
        } finally { if (context.isActive()) context.close(); }
        assertTrue(Files.exists(root.resolve("db.mv.db")));
        ConfigurableApplicationContext reopened = app.run();
        try {
            assertTrue(AdminBootstrapCredentials.take().isEmpty(), "existing admin must not be recreated or shown again");
            assertEquals(storedPasswordHash, reopened.getBean(AppUserRepository.class)
                    .findByUsernameIgnoreCase(adminUsername).orElseThrow().getPassword(), "existing admin password hash remains unchanged");
            assertEquals(200, new TestClient(reopened).get("/api/courses/course-list"));
            int port = reopened.getEnvironment().getProperty("local.server.port", Integer.class);
            CookieManager reopenedCookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
            HttpClient reopenedClient = HttpClient.newBuilder().cookieHandler(reopenedCookies).build();
            URI reopenedBase = URI.create("http://127.0.0.1:" + port);
            HttpResponse<String> csrf = reopenedClient.send(HttpRequest.newBuilder(reopenedBase.resolve("/api/auth/csrf")).GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> login = reopenedClient.send(HttpRequest.newBuilder(reopenedBase.resolve("/api/auth/login"))
                    .header("X-CSRF-TOKEN", csrf.body()).header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("username=" + URLEncoder.encode(adminUsername, StandardCharsets.UTF_8)
                            + "&password=" + URLEncoder.encode(adminPassword, StandardCharsets.UTF_8))).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(204, login.statusCode(), "the initial admin login remains valid after restart");
        } finally { reopened.close(); }
        Files.deleteIfExists(root.resolve("db.mv.db"));
        Files.deleteIfExists(root.resolve("db.trace.db"));
        Files.deleteIfExists(root.resolve("db.lock.db"));
        Files.deleteIfExists(root);
        if (previousDataDir == null) System.clearProperty("regilearn.data-dir");
        else System.setProperty("regilearn.data-dir", previousDataDir);
        if (previousDatasourceUrl == null) System.clearProperty("spring.datasource.url");
        else System.setProperty("spring.datasource.url", previousDatasourceUrl);
    }

    private record TestClient(ConfigurableApplicationContext context) {
        int get(String path) throws Exception {
            int port = context.getEnvironment().getProperty("local.server.port", Integer.class);
            return HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build(), HttpResponse.BodyHandlers.ofString()).statusCode();
        }
    }
}
