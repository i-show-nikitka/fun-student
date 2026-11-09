package com.example.student.configuration;

import com.example.student.model.Role;
import com.example.student.model.Student;
import com.example.student.model.User;
import com.example.student.repository.StudentRepository;
import com.example.student.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AppInitializer: начальные данные при старте")
class AppInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private StudentRepository studentRepository;

    private AppInitializer initializer;

    @BeforeEach
    void setUp() {
        initializer = new AppInitializer(userRepository, passwordEncoder, studentRepository);
    }

    @Test
    @DisplayName("Пустая база -> 3 пользователя и 5 студентов")
    void emptyDatabase_createsUsersAndStudents() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(studentRepository.count()).thenReturn(0L);

        initializer.init();

        ArgumentCaptor<User> users = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(3)).save(users.capture());
        assertThat(users.getAllValues()).extracting(User::getEmail).containsExactly(
                "superadmin@example.com", "admin@example.com", "teacher@example.com");
        assertThat(users.getAllValues().get(0).getRoles()).containsExactly(Role.SUPER_ADMIN);
        assertThat(users.getAllValues()).allSatisfy(u -> assertThat(u.getPassword()).isEqualTo("hash"));

        verify(studentRepository, times(5)).save(any(Student.class));
    }

    @Test
    @DisplayName("Данные уже есть -> ничего не создаётся")
    void filledDatabase_createsNothing() {
        when(userRepository.existsByEmail(anyString())).thenReturn(true);
        when(studentRepository.count()).thenReturn(5L);

        initializer.init();

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(studentRepository, never()).save(any());
    }
}
