package com.example.student.service.impl;

import com.example.student.dto.user.UserRequest;
import com.example.student.dto.user.UserResponse;
import com.example.student.dto.user.UserResponseList;
import com.example.student.exception.EmailAlreadyExistsException;
import com.example.student.exception.EntityNotFoundException;
import com.example.student.mapper.UserMapperImpl;
import com.example.student.model.Role;
import com.example.student.model.User;
import com.example.student.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserServiceImpl: бизнес-логика пользователей")
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(userRepository, new UserMapperImpl(), passwordEncoder);
    }

    private User user(Long id, String email, Set<Role> roles) {
        return User.builder().id(id).email(email).password("hash").roles(roles).build();
    }

    @Test
    @DisplayName("existsByEmail: передаёт вызов в репозиторий")
    void existsByEmail_delegates() {
        when(userRepository.existsByEmail("a@b.ru")).thenReturn(true);

        assertThat(userService.existsByEmail("a@b.ru")).isTrue();
    }

    @Test
    @DisplayName("register: без email регистрация не проходит")
    void register_nullEmail_returnsFalse() {
        boolean result = userService.register(new UserRequest(null, "secret", Set.of(Role.ADMIN)));

        assertThat(result).isFalse();
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("register: занятый email -> false")
    void register_existingEmail_returnsFalse() {
        when(userRepository.existsByEmail("a@b.ru")).thenReturn(true);

        boolean result = userService.register(new UserRequest("a@b.ru", "secret", Set.of(Role.ADMIN)));

        assertThat(result).isFalse();
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("register: новый пользователь сохраняется с зашифрованным паролем")
    void register_newUser_encodesPasswordAndSaves() {
        when(userRepository.existsByEmail("a@b.ru")).thenReturn(false);
        when(passwordEncoder.encode("secret")).thenReturn("hashed");

        boolean result = userService.register(new UserRequest("a@b.ru", "secret", Set.of(Role.ADMIN)));

        assertThat(result).isTrue();
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("hashed");
    }

    @Test
    @DisplayName("register: пустой пароль не шифруется")
    void register_blankPassword_notEncoded() {
        when(userRepository.existsByEmail("a@b.ru")).thenReturn(false);

        boolean result = userService.register(new UserRequest("a@b.ru", "  ", Set.of(Role.ADMIN)));

        assertThat(result).isTrue();
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("findByEmail: находит пользователя")
    void findByEmail_found() {
        User u = user(1L, "a@b.ru", Set.of(Role.ADMIN));
        when(userRepository.findByEmail("a@b.ru")).thenReturn(Optional.of(u));

        assertThat(userService.findByEmail("a@b.ru")).isSameAs(u);
    }

    @Test
    @DisplayName("findByEmail: нет пользователя -> EntityNotFoundException")
    void findByEmail_notFound_throws() {
        when(userRepository.findByEmail("no@b.ru")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findByEmail("no@b.ru"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("User with email no@b.ru not found!");
    }

    @Test
    @DisplayName("findAll: возвращает всех пользователей")
    void findAll_returnsList() {
        when(userRepository.findAll()).thenReturn(List.of(
                user(1L, "one@b.ru", Set.of(Role.ADMIN)),
                user(2L, "two@b.ru", Set.of(Role.TEACHER))));

        UserResponseList result = userService.findAll();

        assertThat(result.getTotalCount()).isEqualTo(2);
        assertThat(result.getResponses()).extracting(UserResponse::getEmail)
                .containsExactly("one@b.ru", "two@b.ru");
    }

    @Test
    @DisplayName("save: занятый email -> EmailAlreadyExistsException")
    void save_duplicateEmail_throws() {
        when(userRepository.existsByEmail("a@b.ru")).thenReturn(true);

        assertThatThrownBy(() -> userService.save(new UserRequest("a@b.ru", "secret", Set.of(Role.ADMIN))))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessage("Email a@b.ru is already exists");
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("save: новый пользователь сохраняется с зашифрованным паролем")
    void save_newUser_encodesAndSaves() {
        when(userRepository.existsByEmail("a@b.ru")).thenReturn(false);
        when(passwordEncoder.encode("secret")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });

        UserResponse result = userService.save(new UserRequest("a@b.ru", "secret", Set.of(Role.TEACHER)));

        assertThat(result.getId()).isEqualTo(42L);
        assertThat(result.getEmail()).isEqualTo("a@b.ru");
        assertThat(result.getRoles()).containsExactly(Role.TEACHER);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("hashed");
    }

    @Test
    @DisplayName("updateUser: меняет роли найденного пользователя")
    void updateUser_changesRoles() {
        User existing = user(1L, "a@b.ru", Set.of(Role.TEACHER));
        when(userRepository.findByEmail("a@b.ru")).thenReturn(Optional.of(existing));

        UserResponse result = userService.updateUser(
                new UserRequest("a@b.ru", null, Set.of(Role.ADMIN, Role.TEACHER)));

        assertThat(existing.getRoles()).containsExactlyInAnyOrder(Role.ADMIN, Role.TEACHER);
        // текущая реализация ничего не возвращает
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("updateUser: неизвестный email -> EntityNotFoundException")
    void updateUser_notFound_throws() {
        when(userRepository.findByEmail("no@b.ru")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateUser(new UserRequest("no@b.ru", null, Set.of(Role.ADMIN))))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("deleteById: вызывает удаление в репозитории")
    void deleteById_delegates() {
        userService.deleteById(4L);

        verify(userRepository).deleteById(4L);
    }
}
