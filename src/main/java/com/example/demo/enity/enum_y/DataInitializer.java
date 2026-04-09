package com.example.demo.enity.enum_y;

import com.example.demo.enity.Role;
import com.example.demo.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private RoleRepository roleRepository;

    @Override
    public void run(String... args) throws Exception {
        if (roleRepository.findByName(ERole.ADMIN).isEmpty()) {
            roleRepository.save(Role.builder().name(ERole.ADMIN).build());
            System.out.println("VIP LOG: Da khoi tao ADMIN (Dep cho Frontend)");
        }

        if (roleRepository.findByName(ERole.USER).isEmpty()) {
            roleRepository.save(Role.builder().name(ERole.USER).build());
            System.out.println("VIP LOG: Da khoi tao USER (Dep cho Frontend)");
        }
    }
}
