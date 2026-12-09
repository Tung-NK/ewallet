package com.example.ewallet.config;

import com.example.ewallet.entity.Role;
import com.example.ewallet.entity.User;
import com.example.ewallet.entity.UserStatus;
import com.example.ewallet.entity.Wallet;
import com.example.ewallet.repository.UserRepository;
import com.example.ewallet.repository.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

/**
 * Tạo tài khoản ADMIN đầu tiên khi khởi động app (idempotent).
 *
 * <p>Cấu hình qua biến môi trường:
 * <ul>
 *   <li>{@code ADMIN_SEED_ENABLED} (default {@code true})
 *   <li>{@code ADMIN_EMAIL}, {@code ADMIN_PASSWORD}, {@code ADMIN_PHONE}
 *   <li>{@code ADMIN_FULL_NAME} (default "System Administrator")
 * </ul>
 *
 * <p>Logic:
 * <ul>
 *   <li>enabled=false → skip
 *   <li>Thiếu email/password/phone → log WARN, skip (app vẫn chạy)
 *   <li>User đã tồn tại với role=ADMIN → log INFO, skip
 *   <li>User đã tồn tại với role=USER → log WARN, KHÔNG tự nâng cấp
 *   <li>Chưa tồn tại → validate password mạnh → tạo User + Wallet
 * </ul>
 *
 * <p><b>Bảo mật:</b> KHÔNG log password.
 */
@Component
public class AdminSeedRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeedRunner.class);

    private static final Pattern PASSWORD_PATTERN =
            Pattern.compile("^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,72}$");

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin.enabled:true}")
    private boolean enabled;

    @Value("${app.seed.admin.email:}")
    private String adminEmail;

    @Value("${app.seed.admin.password:}")
    private String adminPassword;

    @Value("${app.seed.admin.phone:}")
    private String adminPhone;

    @Value("${app.seed.admin.full-name:System Administrator}")
    private String adminFullName;

    public AdminSeedRunner(UserRepository userRepository,
                           WalletRepository walletRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!enabled) {
            log.info("Admin seed disabled, skipping");
            return;
        }

        if (!StringUtils.hasText(adminEmail)
                || !StringUtils.hasText(adminPassword)
                || !StringUtils.hasText(adminPhone)) {
            log.warn("Admin seed enabled but ADMIN_EMAIL/ADMIN_PASSWORD/ADMIN_PHONE "
                    + "is empty, skipping");
            return;
        }

        String normalizedEmail = adminEmail.trim().toLowerCase();
        String normalizedPhone = adminPhone.trim();

        var existing = userRepository.findByEmailOrPhone(normalizedEmail, normalizedPhone);

        if (existing.isPresent()) {
            User user = existing.get();
            if (user.getRole() == Role.ADMIN) {
                log.info("Admin already exists, skipping : name={}", user.getFullName().trim());
            } else {
                log.warn("User with admin email/phone already exists but role={}, "
                                + "not auto-upgrading. Update role manually if intended.",
                        user.getRole());
            }
            return;
        }

        if (!PASSWORD_PATTERN.matcher(adminPassword).matches()) {
            log.error("ADMIN_PASSWORD does not meet strength requirements "
                    + "(8-72 chars, at least 1 uppercase, 1 digit, 1 special char). "
                    + "Skipping seed.");
            return;
        }

        User admin = new User(
                adminFullName.trim(),
                normalizedEmail,
                normalizedPhone,
                passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        userRepository.save(admin);

        walletRepository.save(new Wallet(admin.getId()));

        // KHÔNG log password — chỉ log email
        log.info("Admin seed created: name={}", adminFullName.trim());
    }
}