package com.example.student.mapper;

import com.example.student.dto.user.UserRequest;
import com.example.student.dto.user.UserResponse;
import com.example.student.dto.user.UserResponseList;
import com.example.student.model.Role;
import com.example.student.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserMapperImpl: преобразование пользователей в DTO и обратно")
class UserMapperImplTest {

    private final UserMapperImpl mapper = new UserMapperImpl();

    @Test
    @DisplayName("Ответ содержит id, email и роли, но не пароль")
    void toResponse_copiesIdEmailRoles() {
        User user = User.builder().id(5L).email("a@b.ru").password("hash").roles(Set.of(Role.ADMIN)).build();

        UserResponse result = mapper.toResponse(user);

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getEmail()).isEqualTo("a@b.ru");
        assertThat(result.getRoles()).containsExactly(Role.ADMIN);
    }

    @Test
    @DisplayName("Запрос превращается в сущность")
    void toEntity_copiesFields() {
        UserRequest request = new UserRequest("a@b.ru", "secret", Set.of(Role.TEACHER));

        User result = mapper.toEntity(request);

        assertThat(result.getId()).isNull();
        assertThat(result.getEmail()).isEqualTo("a@b.ru");
        assertThat(result.getPassword()).isEqualTo("secret");
        assertThat(result.getRoles()).containsExactly(Role.TEACHER);
    }

    @Test
    @DisplayName("Список пользователей превращается в ответ со счётчиком")
    void toListResponse_buildsListAndCount() {
        List<User> users = List.of(
                User.builder().id(1L).email("one@b.ru").password("p").roles(Set.of(Role.ADMIN)).build(),
                User.builder().id(2L).email("two@b.ru").password("p").roles(Set.of(Role.TEACHER)).build());

        UserResponseList result = mapper.toListResponse(users);

        assertThat(result.getTotalCount()).isEqualTo(2);
        assertThat(result.getResponses()).extracting(UserResponse::getEmail)
                .containsExactly("one@b.ru", "two@b.ru");
    }

    @Test
    @DisplayName("У нового пользователя через builder роли по умолчанию пустые")
    void builder_defaultRolesEmpty() {
        User user = User.builder().email("x@y.ru").password("p").build();

        assertThat(user.getRoles()).isEmpty();
    }
}
