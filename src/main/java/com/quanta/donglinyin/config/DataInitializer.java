package com.quanta.donglinyin.config;

import com.quanta.donglinyin.auth.Role;
import com.quanta.donglinyin.auth.UserEntity;
import com.quanta.donglinyin.auth.UserRepository;
import com.quanta.donglinyin.equipment.EquipmentEntity;
import com.quanta.donglinyin.equipment.EquipmentRepository;
import com.quanta.donglinyin.equipment.EquipmentStatus;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;

@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner seedData(UserRepository users, EquipmentRepository equipments, PasswordEncoder encoder) {
        return args -> {
            if (users.count() == 0) {
                users.saveAll(List.of(
                        new UserEntity("stu_a", encoder.encode("StuA@12345"), Role.STUDENT),
                        new UserEntity("stu_b", encoder.encode("StuB@12345"), Role.STUDENT),
                        new UserEntity("admin", encoder.encode("Admin@12345"), Role.ADMIN)
                ));
            }
            if (equipments.count() == 0) {
                Instant createdAt = Instant.parse("2026-02-01T01:00:00Z");
                equipments.saveAll(List.of(
                        new EquipmentEntity("示波器", "DS1102Z-E", "仪器", EquipmentStatus.AVAILABLE,
                                1, "A-301 实验台", createdAt, createdAt),
                        new EquipmentEntity("万用表", "UT61E", "仪器", EquipmentStatus.AVAILABLE,
                                3, "A-302 实验台", createdAt, createdAt),
                        new EquipmentEntity("3D 打印机", "Ender-3", "仪器", EquipmentStatus.MAINTENANCE,
                                1, "B-101", createdAt, createdAt)
                ));
            }
        };
    }
}
