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
        task.setId(1); // так как история не создает задачи, а лишь хранит

        historyManager.add(task);
        historyManager.add(task);

        List<Task> history = historyManager.getHistory();
        assertEquals(1, history.size());
    }

    // Удаление
    @Test
    void shouldRemoveFromBeginningMiddleAndEnd() {
        Task task1 = new Task("Задача 1", "Описание");
        task1.setId(1);
        Task task2 = new Task("Задача 2", "Описание");
        task2.setId(2);
        Task task3 = new Task("Задача 3", "Описание");
        task3.setId(3);
        Task task4 = new Task("Задача 4", "Описание");
        task4.setId(4);
        Task task5 = new Task("Задача 5", "Описание");
        task5.setId(5);

        historyManager.add(task1);
        historyManager.add(task2);
        historyManager.add(task3);
        historyManager.add(task4);
        historyManager.add(task5);

        // Начало
        historyManager.remove(task1.getId());
        // Середина
        historyManager.remove(task3.getId());
        // Конец
        historyManager.remove(task5.getId());

        List<Task> history = historyManager.getHistory();
        assertEquals(2, history.size());
        assertEquals(task2, history.get(0));
        assertEquals(task4, history.get(1));
    }
    

}

