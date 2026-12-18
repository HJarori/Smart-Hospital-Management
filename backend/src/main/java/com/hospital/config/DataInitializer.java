package com.hospital.config;

import com.hospital.entity.Admin;
import com.hospital.repository.AdminRepository;
import com.hospital.security.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private AdminRepository adminRepository;

    @Value("${app.admin.username:admin}")
    private String adminUsername;

    @Value("${app.admin.email:admin@hospital.com}")
    private String adminEmail;

    @Value("${app.admin.name:Hospital Admin}")
    private String adminName;

    @Value("${app.admin.password:admin123}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        // Ensure strictly one default Admin account exists
        if (adminRepository.count() == 0) {
            Admin admin = new Admin();
            admin.setUsername(adminUsername);
            admin.setEmail(adminEmail);
            admin.setName(adminName);
            admin.setPasswordHash(PasswordUtil.hash(adminPassword));
            adminRepository.save(admin);
        }
    }
}
