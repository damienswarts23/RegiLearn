package za.ac.mycput.studentregistrationsystembackend.Config;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

import za.ac.mycput.studentregistrationsystembackend.Domain.AppUser;
import za.ac.mycput.studentregistrationsystembackend.Domain.Role;
import za.ac.mycput.studentregistrationsystembackend.Repository.AppUserRepository;

@Configuration
public class DataInitializer {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Bean
    CommandLineRunner initializeAdmin(AppUserRepository users, PasswordEncoder encoder, Environment environment,
                                      @Value("${app.admin.username:admin@cput.ac.za}") String username,
                                      @Value("${app.admin.password:}") String configuredPassword,
                                      @Value("${app.admin.name:Damien Swarts}") String name) {
        return args -> {
            if (users.existsByRole(Role.ADMIN)) {
                log.info("Administrator bootstrap skipped because an administrator already exists.");
                return;
            }
            if (users.findByUsernameIgnoreCase(username).isPresent()) {
                throw new IllegalStateException("The configured initial administrator username is already in use. Set REGILEARN_ADMIN_USERNAME to an unused username.");
            }

            boolean desktopProfile = Arrays.asList(environment.getActiveProfiles()).contains("desktop");
            boolean generatedForDesktop = configuredPassword == null || configuredPassword.isBlank();
            if (generatedForDesktop && !desktopProfile) {
                log.warn("No administrator was provisioned. Set REGILEARN_ADMIN_PASSWORD before first development startup.");
                return;
            }

            String initialPassword = generatedForDesktop ? generateInitialPassword() : configuredPassword;
            users.save(new AppUser(username, encoder.encode(initialPassword), Role.ADMIN, name, null));
            if (generatedForDesktop) AdminBootstrapCredentials.publish(username, initialPassword);
            log.info("Initial administrator account created; the password is not written to logs.");
        };
    }

    private static String generateInitialPassword() {
        while (true) {
            byte[] random = new byte[24];
            SECURE_RANDOM.nextBytes(random);
            String password = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
            Arrays.fill(random, (byte) 0);
            if (password.chars().anyMatch(Character::isUpperCase)
                    && password.chars().anyMatch(Character::isLowerCase)
                    && password.chars().anyMatch(Character::isDigit)) return password;
        }
    }
}
