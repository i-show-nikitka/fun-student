package com.example.student.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Вход и полный путь с настоящим JWT: login -> токен -> запрос с заголовком Authorization.
 * Пользователи admin/teacher/superadmin создаются AppInitializer при старте контекста.
 */
@SpringBootTest
@DisplayName("AuthController: вход и работа с JWT")
class AuthControllerIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private String loginJson(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private String obtainToken(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    @Test
    @DisplayName("Верные логин и пароль -> токен, тип Bearer, срок и роли")
    void login_success() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("admin@example.com", "admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_ADMIN"));
    }

    @Test
    @DisplayName("Неверный пароль -> ошибка 4xx, токена нет")
    void login_wrongPassword() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("admin@example.com", "wrong")))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("Валидация: некорректный email -> 400")
    void login_invalidEmail_badRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("not-an-email", "admin")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Валидация: пустой пароль -> 400")
    void login_blankPassword_badRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("admin@example.com", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Валидация: пустое тело -> 400")
    void login_emptyBody_badRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("С токеном админа список студентов доступен")
    void token_allowsAccess() throws Exception {
        String token = obtainToken("admin@example.com", "admin");

        mockMvc.perform(get("/api/v1/student").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").isArray());
    }

    @Test
    @DisplayName("С токеном преподавателя создать студента нельзя -> 403")
    void teacherToken_cannotCreate() throws Exception {
        String token = obtainToken("teacher@example.com", "teacher");

        mockMvc.perform(post("/api/v1/student/save")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"surname\":\"Y\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Битый токен -> 401 с описанием ошибки")
    void brokenToken_unauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/student").header("Authorization", "Bearer garbage"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    @DisplayName("Без токена -> доступ запрещён")
    void noToken_denied() throws Exception {
        mockMvc.perform(get("/api/v1/student"))
                .andExpect(status().is4xxClientError());
    }
}
