package exercise.article;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import exercise.worker.Worker;
import exercise.worker.WorkerImpl;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WorkerImplTest {

    @Mock
    private Library library;

    private Worker worker;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        worker = new WorkerImpl(library);
    }

    @Test
    @DisplayName("getCatalog() - возвращает названия статей в алфавитном порядке")
    void getCatalog_returnsSortedArticleNames() {
        List<String> unsortedTitles = List.of("Java", "Algorithms", "Spring");
        when(library.getAllTitles()).thenReturn(unsortedTitles);

        String catalog = worker.getCatalog();

        assertTrue(catalog.contains("Algorithms"));
        assertTrue(catalog.contains("Java"));
        assertTrue(catalog.contains("Spring"));

        int indexAlg = catalog.indexOf("Algorithms");
        int indexJava = catalog.indexOf("Java");
        int indexSpring = catalog.indexOf("Spring");

        assertTrue(indexAlg < indexJava, "Algorithms должен быть раньше Java");
        assertTrue(indexJava < indexSpring, "Java должен быть раньше Spring");
    }

    @Test
    @DisplayName("addNewArticles сохраняет статьи в библиотеку по годам")
    void addNewArticles_savesArticlesToLibraryByYear() {
        Article article = new Article("Java", "Текст", "Автор", LocalDate.of(2023, 1, 1));

        worker.addNewArticles(List.of(article));

        verify(library, times(1)).store(eq(2023), anyList());
        verify(library, times(1)).updateCatalog();
    }

    @Test
    @DisplayName("getCatalog возвращает пустую строку (или результат без названий), если библиотека пуста")
    void getCatalog_returnsEmpty_whenLibraryIsEmpty() {
        when(library.getAllTitles()).thenReturn(Collections.emptyList());
        String catalog = worker.getCatalog();
        assertFalse(catalog.contains("Java"));
        assertFalse(catalog.contains("Algorithms"));
    }

    @Test
    @DisplayName("getCatalog выбрасывает NullPointerException, если библиотека вернула null (баг в коде)")
    void getCatalog_handlesNullLibrary() {
        when(library.getAllTitles()).thenReturn(null);
        assertThrows(NullPointerException.class, () -> {
            worker.getCatalog();
        });
    }

    @Test
    @DisplayName("addNewArticles корректно обрабатывает дубликаты")
    void addNewArticles_handlesDuplicates() {
        Article article = new Article("Java", "Текст", "Автор", LocalDate.now());

        worker.addNewArticles(List.of(article, article));

        verify(library, times(1)).store(anyInt(), anyList());
        verify(library, times(1)).updateCatalog();
    }
}