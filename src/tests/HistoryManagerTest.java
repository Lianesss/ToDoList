package tests;

import interfaces.HistoryManager;
import managers.InMemoryHistoryManager;
import models.Task;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoryManagerTest {
    private HistoryManager historyManager;

    @BeforeEach
    void setUp() {
        historyManager = new InMemoryHistoryManager();
    }

    // Пустая история
    @Test
    void shouldReturnEmptyHistory() {
        assertTrue(historyManager.getHistory().isEmpty());
    }

    // Дублирование
    @Test
    void shouldNotAddDuplicate() {
        Task task = new Task("Задача", "Описание");
        task.setId(1);

        historyManager.add(task);
        historyManager.add(task);

        List<Task> history = historyManager.getHistory();
        assertEquals(1, history.size());
    }

    // Удаление
    @Test
    void shouldRemoveFromBeginning() {
        Task task1 = new Task("Задача 1", "Описание");
        task1.setId(1);
        Task task2 = new Task("Задача 2", "Описание");
        task2.setId(2);
        Task task3 = new Task("Задача 3", "Описание");
        task3.setId(3);

        historyManager.add(task1);
        historyManager.add(task2);
        historyManager.add(task3);

        historyManager.remove(task1.getId());

        List<Task> history = historyManager.getHistory();
        assertEquals(2, history.size());
        assertEquals(task2, history.get(0));
        assertEquals(task3, history.get(1));
    }

    @Test
    void shouldRemoveFromMiddle() {
        Task task1 = new Task("Задача 1", "Описание");
        task1.setId(1);
        Task task2 = new Task("Задача 2", "Описание");
        task2.setId(2);
        Task task3 = new Task("Задача 3", "Описание");
        task3.setId(3);

        historyManager.add(task1);
        historyManager.add(task2);
        historyManager.add(task3);

        historyManager.remove(task2.getId());

        List<Task> history = historyManager.getHistory();
        assertEquals(2, history.size());
        assertEquals(task1, history.get(0));
        assertEquals(task3, history.get(1));
    }

    @Test
    void shouldRemoveFromEnd() {
        Task task1 = new Task("Задача 1", "Описание");
        task1.setId(1);
        Task task2 = new Task("Задача 2", "Описание");
        task2.setId(2);
        Task task3 = new Task("Задача 3", "Описание");
        task3.setId(3);

        historyManager.add(task1);
        historyManager.add(task2);
        historyManager.add(task3);

        historyManager.remove(task3.getId());

        List<Task> history = historyManager.getHistory();
        assertEquals(2, history.size());
        assertEquals(task1, history.get(0));
        assertEquals(task2, history.get(1));
    }

}

