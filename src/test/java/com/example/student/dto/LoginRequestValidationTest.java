package com.example.student.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("LoginRequest: валидация полей входа")
class LoginRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.byDefaultProvider()
                .configure()
                .messageInterpolator(new ParameterMessageInterpolator())
                .buildValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private Set<String> messages(LoginRequest request) {
        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);
        return violations.stream().map(ConstraintViolation::getMessage).collect(java.util.stream.Collectors.toSet());
    }

    @Test
    @DisplayName("Корректные email и пароль проходят валидацию")
    void valid_noViolations() {
        assertThat(messages(new LoginRequest("admin@example.com", "admin"))).isEmpty();
    }

    @Test
    @DisplayName("Пустой email -> «Email обязателен»")
    void emptyEmail() {
        assertThat(messages(new LoginRequest("", "admin"))).containsExactly("Email обязателен");
    }

    @Test
    @DisplayName("email без @ -> «Некорректный email»")
    void invalidEmail() {
        assertThat(messages(new LoginRequest("admin.example.com", "admin"))).containsExactly("Некорректный email");
    }

    @Test
    @DisplayName("Пустой пароль -> «Пароль обязателен»")
    void blankPassword() {
        assertThat(messages(new LoginRequest("admin@example.com", "   "))).containsExactly("Пароль обязателен");
    }

    @Test
    @DisplayName("Оба поля null -> две ошибки")
    void bothNull() {
        assertThat(messages(new LoginRequest(null, null)))
                .containsExactlyInAnyOrder("Email обязателен", "Пароль обязателен");
    }
}
