package exercise.article;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class User {
    private int id;
    private String name;
    private String email;

    public User(int id, String name, String email) {
        this.id = id;
        this.email = email;
        this.name = name;
    }
    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
}

class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String message) {
        super(message);
    }
}

interface UserRepository {
    Optional<User> findById(int id);
    User save(User user);
    void deleteById(int id);
}

interface EmailService {
    void sendWelcomeEmail(String email);
}

class UserService {
    private final UserRepository repository;
    private final EmailService emailService;

    public UserService(UserRepository repository, EmailService emailService) {
        this.repository = repository;
        this.emailService = emailService;
    }

    public User getUser(int id) {
        return repository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Нет пользователя с id=" + id));
    }

    public User createUser(String name, String email) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя пустое");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Плохой email");
        }
        User saved = repository.save(new User(0, name, email));
        emailService.sendWelcomeEmail(email);
        return saved;
    }

    public void deleteUser(int id) {
        if (repository.findById(id).isPresent()) {
            repository.deleteById(id);
        }
    }
}

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    UserRepository repository;

    @Mock
    EmailService emailService;

    @InjectMocks
    UserService userService;

    @Test
    @DisplayName("getUser: пользователь найден - возвращает его")
    void getUser_existing_returnsUser() {
        User anna = new User(1, "Anna", "anna@test.com");
        when(repository.findById(1)).thenReturn(Optional.of(anna));

        User result = userService.getUser(1);

        assertEquals("Anna", result.getName());
        verify(repository).findById(1);
    }

    @Test
    @DisplayName("getUser: пользователь не найден - исключение")
    void getUser_notFound_throwsException() {
        when(repository.findById(99)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getUser(99));
    }

    @Test
    @DisplayName("createUser: создаёт пользователя и отправляет email")
    void createUser_valid_savesAndSendsEmail() {
        User saved = new User(1, "Ivan", "ivan@test.com");
        when(repository.save(any(User.class))).thenReturn(saved);

        User result = userService.createUser("Ivan", "ivan@test.com");

        assertEquals("Ivan", result.getName());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());
        assertEquals("ivan@test.com", captor.getValue().getEmail());

        verify(emailService).sendWelcomeEmail("ivan@test.com");
    }

    @Test
    @DisplayName("createUser: пустое имя - ошибка, save не вызывается")
    void createUser_invalid_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> userService.createUser("", "ivan@test.com"));

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("deleteUser: пользователь есть - удаляет")
    void deleteUser_exists_deletes() {
        when(repository.findById(1)).thenReturn(Optional.of(new User(1, "Anna", "a@b.c")));

        userService.deleteUser(1);

        verify(repository).deleteById(1);
    }

    @Test
    @DisplayName("deleteUser: пользователя нет - ничего не удаляет")
    void deleteUser_notExists_doesNothing() {
        when(repository.findById(2)).thenReturn(Optional.empty());

        userService.deleteUser(2);

        verify(repository, never()).deleteById(anyInt());
    }
}