package com.example.student.controller;

import com.example.student.model.Role;
import com.example.student.model.User;
import com.example.student.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Эндпоинты /api/v1/users: доступны только SUPER_ADMIN.
 */
@SpringBootTest
@Transactional
@DisplayName("UserController: управление пользователями")
class UserControllerIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    @DisplayName("Суперадмин видит список пользователей")
    void superAdmin_getAll() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responses").isArray())
                .andExpect(jsonPath("$.responses[*].email", hasItem("admin@example.com")))
                .andExpect(jsonPath("$.responses[*].email", hasItem("teacher@example.com")));
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    @DisplayName("Создание пользователя: пароль сохраняется в зашифрованном виде")
    void superAdmin_create() throws Exception {
        String body = "{\"email\":\"new.teacher@example.com\",\"password\":\"secret123\",\"roles\":[\"TEACHER\"]}";

        mockMvc.perform(post("/api/v1/users/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("new.teacher@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("TEACHER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        User saved = userRepository.findByEmail("new.teacher@example.com").orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("secret123").startsWith("$2");
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    @DisplayName("Изменение ролей пользователя")
    void superAdmin_updateRoles() throws Exception {
        User teacher = userRepository.findByEmail("teacher@example.com").orElseThrow();

        mockMvc.perform(put("/api/v1/users/" + teacher.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"teacher@example.com\",\"roles\":[\"TEACHER\",\"ADMIN\"]}"))
                .andExpect(status().isOk());

        assertThat(userRepository.findByEmail("teacher@example.com").orElseThrow().getRoles())
                .containsExactlyInAnyOrder(Role.TEACHER, Role.ADMIN);
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    @DisplayName("Удаление пользователя")
    void superAdmin_delete() throws Exception {
        User temp = userRepository.save(User.builder()
                .email("temp@example.com").password("x").roles(Set.of(Role.TEACHER)).build());

        mockMvc.perform(delete("/api/v1/users/" + temp.getId()))
                .andExpect(status().isOk());

        assertThat(userRepository.existsByEmail("temp@example.com")).isFalse();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Админ не имеет доступа к пользователям -> 403")
    void admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    @DisplayName("Преподаватель не может создавать пользователей -> 403")
    void teacher_create_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/users/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@example.com\",\"password\":\"p\",\"roles\":[\"ADMIN\"]}"))
                .andExpect(status().isForbidden());
    }
}
