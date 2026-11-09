package com.example.student;

import com.example.student.repository.StudentRepository;
import com.example.student.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DisplayName("Приложение стартует и создаёт начальные данные")
class StudentApplicationTests {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Test
    @DisplayName("Контекст поднимается, тестовые пользователи и студенты созданы")
    void contextLoads() {
        assertThat(userRepository.existsByEmail("superadmin@example.com")).isTrue();
        assertThat(userRepository.existsByEmail("admin@example.com")).isTrue();
        assertThat(userRepository.existsByEmail("teacher@example.com")).isTrue();
        assertThat(studentRepository.count()).isGreaterThanOrEqualTo(5);
    }
}
