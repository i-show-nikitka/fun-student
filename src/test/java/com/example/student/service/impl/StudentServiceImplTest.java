package com.example.student.service.impl;

import com.example.student.dto.StudentFullResponse;
import com.example.student.dto.StudentRequest;
import com.example.student.dto.StudentResponse;
import com.example.student.dto.StudentResponseList;
import com.example.student.dto.StudentUpdateRequest;
import com.example.student.exception.EntityNotFoundException;
import com.example.student.mapper.StudentMapperImpl;
import com.example.student.model.Student;
import com.example.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("StudentServiceImpl: бизнес-логика студентов")
class StudentServiceImplTest {

    @Mock
    private StudentRepository studentRepository;

    private StudentServiceImpl studentService;

    @BeforeEach
    void setUp() {
        // настоящий маппер + замоканный репозиторий
        studentService = new StudentServiceImpl(studentRepository, new StudentMapperImpl());
    }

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
    @DisplayName("save: сохраняет студента и возвращает его с id")
    void save_persistsAndReturnsResponse() {
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> {
            Student s = inv.getArgument(0);
            s.setId(10L);
            return s;
        });

        StudentResponse result = studentService.save(
                new StudentRequest("Иван", "Петров", "+79001112233", "ivan@mail.ru"));

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getName()).isEqualTo("Иван");
        ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
        verify(studentRepository).save(captor.capture());
        assertThat(captor.getValue().getPhoneNumber()).isEqualTo("+79001112233");
        assertThat(captor.getValue().getEmail()).isEqualTo("ivan@mail.ru");
    }

    @Test
    @DisplayName("findById: возвращает полную информацию о студенте")
    void findById_found() {
        when(studentRepository.findById(1L))
                .thenReturn(Optional.of(student(1L, "Иван", "Петров", "+7900", "ivan@mail.ru")));

        StudentFullResponse result = studentService.findById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getPhoneNumber()).isEqualTo("+7900");
        assertThat(result.getEmail()).isEqualTo("ivan@mail.ru");
    }

    @Test
    @DisplayName("findById: несуществующий id -> EntityNotFoundException")
    void findById_notFound_throws() {
        when(studentRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.findById(5L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Student with ID 5 not found!");
    }

    @Test
    @DisplayName("findAll: возвращает всех студентов и их количество")
    void findAll_returnsList() {
        when(studentRepository.findAll()).thenReturn(List.of(
                student(1L, "Иван", "Петров", null, null),
                student(2L, "Анна", "Смирнова", null, null)));

        StudentResponseList result = studentService.findAll();

        assertThat(result.getTotalCount()).isEqualTo(2);
        assertThat(result.getResponse()).hasSize(2);
    }

    @Test
    @DisplayName("update: меняет телефон и email")
    void update_changesPhoneAndEmail() {
        Student existing = student(1L, "Иван", "Петров", "old-phone", "old@mail.ru");
        when(studentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(studentRepository.save(existing)).thenReturn(existing);

        StudentResponse result = studentService.update(1L, new StudentUpdateRequest("new-phone", "new@mail.ru"));

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(existing.getPhoneNumber()).isEqualTo("new-phone");
        assertThat(existing.getEmail()).isEqualTo("new@mail.ru");
    }

    @Test
    @DisplayName("update: null-поля не затирают старые значения")
    void update_nullFieldsKeepOldValues() {
        Student existing = student(1L, "Иван", "Петров", "old-phone", "old@mail.ru");
        when(studentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(studentRepository.save(existing)).thenReturn(existing);

        studentService.update(1L, new StudentUpdateRequest(null, null));

        assertThat(existing.getPhoneNumber()).isEqualTo("old-phone");
        assertThat(existing.getEmail()).isEqualTo("old@mail.ru");
    }

    @Test
    @DisplayName("update: несуществующий студент -> исключение, ничего не сохраняется")
    void update_notFound_throws() {
        when(studentRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.update(9L, new StudentUpdateRequest("p", "e@mail.ru")))
                .isInstanceOf(EntityNotFoundException.class);
        verify(studentRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteById: вызывает удаление в репозитории")
    void deleteById_delegates() {
        studentService.deleteById(3L);

        verify(studentRepository).deleteById(3L);
    }
}
