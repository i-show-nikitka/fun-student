package com.example.student.controller;

import com.example.student.model.Student;
import com.example.student.repository.StudentRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Эндпоинты /api/v1/student и права ролей.
 * {@code @Transactional}: изменения каждого теста откатываются, тесты не мешают друг другу.
 */
@SpringBootTest
@Transactional
@DisplayName("StudentController: CRUD студентов и права доступа")
class StudentControllerIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private StudentRepository studentRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private Student saveStudent(String name, String surname, String phone, String email) {
        Student s = new Student();
        s.setName(name);
        s.setSurname(surname);
        s.setPhoneNumber(phone);
        s.setEmail(email);
        return studentRepository.save(s);
    }

    // ---------- чтение ----------

    @Test
    @WithMockUser(roles = "TEACHER")
    @DisplayName("Преподаватель видит список студентов")
    void teacher_getList() throws Exception {
        mockMvc.perform(get("/api/v1/student"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").isArray())
                .andExpect(jsonPath("$.totalCount").value(greaterThanOrEqualTo(5)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Карточка студента содержит контакты")
    void admin_getById() throws Exception {
        Student s = saveStudent("Ivan", "Petrov", "+79001112233", "ivan@mail.ru");

        mockMvc.perform(get("/api/v1/student/" + s.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(s.getId()))
                .andExpect(jsonPath("$.name").value("Ivan"))
                .andExpect(jsonPath("$.phoneNumber").value("+79001112233"))
                .andExpect(jsonPath("$.email").value("ivan@mail.ru"));
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    @DisplayName("Эндпоинт /info/{id} отдаёт то же, что /{id}")
    void teacher_getInfo() throws Exception {
        Student s = saveStudent("Anna", "Smirnova", null, null);

        mockMvc.perform(get("/api/v1/student/info/" + s.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.surname").value("Smirnova"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Несуществующий студент -> 404 и тело AppError")
    void getById_notFound() throws Exception {
        mockMvc.perform(get("/api/v1/student/987654"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statusCode").value(404))
                .andExpect(jsonPath("$.message").exists());
    }

    // ---------- создание ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Админ создаёт студента, телефон приходит в поле phone_number")
    void admin_create() throws Exception {
        String body = "{\"name\":\"Oleg\",\"surname\":\"Kotov\",\"phone_number\":\"+79990001122\",\"email\":\"oleg@mail.ru\"}";

        String response = mockMvc.perform(post("/api/v1/student/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Oleg"))
                .andExpect(jsonPath("$.surname").value("Kotov"))
                .andReturn().getResponse().getContentAsString();

        Number id = com.jayway.jsonpath.JsonPath.read(response, "$.id");
        Student saved = studentRepository.findById(id.longValue()).orElseThrow();
        assertThat(saved.getPhoneNumber()).isEqualTo("+79990001122");
        assertThat(saved.getEmail()).isEqualTo("oleg@mail.ru");
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    @DisplayName("Преподаватель не может создать студента -> 403")
    void teacher_create_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/student/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"surname\":\"Y\"}"))
                .andExpect(status().isForbidden());
    }

    // ---------- изменение ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Админ меняет телефон и email")
    void admin_update() throws Exception {
        Student s = saveStudent("Ivan", "Petrov", "old", "old@mail.ru");

        mockMvc.perform(put("/api/v1/student/" + s.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneNumber\":\"+70000000000\",\"email\":\"new@mail.ru\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(s.getId()));

        Student updated = studentRepository.findById(s.getId()).orElseThrow();
        assertThat(updated.getPhoneNumber()).isEqualTo("+70000000000");
        assertThat(updated.getEmail()).isEqualTo("new@mail.ru");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Изменение несуществующего студента -> 404")
    void admin_update_notFound() throws Exception {
        mockMvc.perform(put("/api/v1/student/987654")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneNumber\":\"1\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    @DisplayName("Преподаватель не может менять студента -> 403")
    void teacher_update_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/student/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneNumber\":\"1\"}"))
                .andExpect(status().isForbidden());
    }

    // ---------- удаление ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Админ удаляет студента")
    void admin_delete() throws Exception {
        Student s = saveStudent("Temp", "Student", null, null);

        mockMvc.perform(delete("/api/v1/student/" + s.getId()))
                .andExpect(status().isOk());

        assertThat(studentRepository.findById(s.getId())).isEmpty();
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    @DisplayName("Преподаватель не может удалять -> 403")
    void teacher_delete_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/student/1"))
                .andExpect(status().isForbidden());
    }

    // ---------- чужие роли ----------

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    @DisplayName("Суперадмин не имеет доступа к студентам -> 403")
    void superAdmin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/student"))
                .andExpect(status().isForbidden());
    }
}
