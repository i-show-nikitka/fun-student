package com.example.student.mapper;

import com.example.student.dto.StudentFullResponse;
import com.example.student.dto.StudentRequest;
import com.example.student.dto.StudentResponse;
import com.example.student.dto.StudentResponseList;
import com.example.student.model.Student;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("StudentMapperImpl: преобразование студентов в DTO и обратно")
class StudentMapperImplTest {

    private final StudentMapperImpl mapper = new StudentMapperImpl();

    private Student student(Long id, String name, String surname, String phone, String email) {
        Student s = new Student();
        s.setId(id);
        s.setName(name);
        s.setSurname(surname);
        s.setPhoneNumber(phone);
        s.setEmail(email);
        return s;
    }

    @Test
    @DisplayName("Запрос превращается в сущность со всеми полями")
    void requestToStudent_copiesAllFields() {
        StudentRequest request = new StudentRequest("Иван", "Петров", "+79001112233", "ivan@mail.ru");

        Student result = mapper.requestToStudent(request);

        assertThat(result.getId()).isNull();
        assertThat(result.getName()).isEqualTo("Иван");
        assertThat(result.getSurname()).isEqualTo("Петров");
        assertThat(result.getPhoneNumber()).isEqualTo("+79001112233");
        assertThat(result.getEmail()).isEqualTo("ivan@mail.ru");
    }

    @Test
    @DisplayName("Полный ответ содержит контакты студента")
    void studentToFullResponse_copiesAllFields() {
        Student s = student(7L, "Иван", "Петров", "+79001112233", "ivan@mail.ru");

        StudentFullResponse result = mapper.studentToFullResponse(s);

        assertThat(result.getId()).isEqualTo(7L);
        assertThat(result.getName()).isEqualTo("Иван");
        assertThat(result.getSurname()).isEqualTo("Петров");
        assertThat(result.getPhoneNumber()).isEqualTo("+79001112233");
        assertThat(result.getEmail()).isEqualTo("ivan@mail.ru");
    }

    @Test
    @DisplayName("Краткий ответ содержит только id, имя и фамилию")
    void studentToResponse_copiesIdNameSurname() {
        Student s = student(3L, "Анна", "Смирнова", "+7900", "anna@mail.ru");

        StudentResponse result = mapper.studentToResponse(s);

        assertThat(result.getId()).isEqualTo(3L);
        assertThat(result.getName()).isEqualTo("Анна");
        assertThat(result.getSurname()).isEqualTo("Смирнова");
    }

    @Test
    @DisplayName("Список студентов превращается в ответ со счётчиком")
    void studentListToStudentResponseList_buildsListAndCount() {
        List<Student> students = List.of(
                student(1L, "Иван", "Петров", null, null),
                student(2L, "Анна", "Смирнова", null, null));

        StudentResponseList result = mapper.studentListToStudentResponseList(students);

        assertThat(result.getTotalCount()).isEqualTo(2);
        assertThat(result.getResponse()).hasSize(2);
        assertThat(result.getResponse().get(0).getId()).isEqualTo(1L);
        assertThat(result.getResponse().get(1).getName()).isEqualTo("Анна");
    }

    @Test
    @DisplayName("Пустой список даёт пустой ответ с нулевым счётчиком")
    void studentListToStudentResponseList_emptyList() {
        StudentResponseList result = mapper.studentListToStudentResponseList(List.of());

        assertThat(result.getTotalCount()).isZero();
        assertThat(result.getResponse()).isEmpty();
    }
}
