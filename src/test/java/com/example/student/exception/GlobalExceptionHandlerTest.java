package com.example.student.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GlobalExceptionHandler: ответы при ошибках")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("EntityNotFoundException -> 404 и тело AppError")
    void entityNotFound_returns404() {
        ResponseEntity<AppError> response =
                handler.catchEntityNotFoundException(new EntityNotFoundException("Student with ID 1 not found!"));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatusCode()).isEqualTo(404);
        assertThat(response.getBody().getMessage()).isEqualTo("Student with ID 1 not found!");
    }

    @Test
    @DisplayName("Исключения хранят переданное сообщение")
    void exceptions_keepMessage() {
        assertThat(new EmailAlreadyExistsException("dup").getMessage()).isEqualTo("dup");
        assertThat(new EntityNotFoundException("nf").getMessage()).isEqualTo("nf");
    }
}
