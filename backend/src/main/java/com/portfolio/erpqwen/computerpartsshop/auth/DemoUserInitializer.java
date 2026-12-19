package com.portfolio.erpqwen.computerpartsshop.auth;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates the two demo logins on first start. Passwords are for the local demo only. */
@Component
class DemoUserInitializer implements ApplicationRunner {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    DemoUserInitializer(AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        create("manager", "manager", "Morgan Reyes", AppUser.Role.MANAGER);
        create("sales", "sales", "Sam Okafor", AppUser.Role.SALES);
    }

    private void create(String username, String password, String displayName, AppUser.Role role) {
        if (!users.existsByUsername(username)) {
            users.save(new AppUser(username, passwordEncoder.encode(password), displayName, role));
        }
    }
}
