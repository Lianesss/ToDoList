package tests;

import managers.FileBackedTaskManager;
import models.Epic;
import models.Task;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileBackedTaskManagerSaveTest {

    // Пустой список задач
    @Test
    void shouldSaveAndLoadEmptyList() throws IOException {
        File file = File.createTempFile("tasks", ".csv");
        FileBackedTaskManager manager = new FileBackedTaskManager(file);

        FileBackedTaskManager loaded = FileBackedTaskManager.loadFromFile(file);

        assertTrue(loaded.getAllTasks().isEmpty());
        assertTrue(loaded.getAllEpics().isEmpty());
        assertTrue(loaded.getAllSubTasks().isEmpty());
    }

    // Эпик без подзадач
    @Test
    void shouldSaveAndLoadEpicWithoutSubtasks() throws IOException {
        File file = File.createTempFile("tasks", ".csv");
        FileBackedTaskManager manager = new FileBackedTaskManager(file);

        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));

        FileBackedTaskManager loaded = FileBackedTaskManager.loadFromFile(file);

        assertEquals(1, loaded.getAllEpics().size());
        assertEquals(epic.getName(), loaded.getEpicById(epic.getId()).getName());
        assertTrue(loaded.getAllSubTasks().isEmpty());
    }

    // Пустой список истории
    @Test
    void shouldSaveAndLoadEmptyHistory() throws IOException {
        File file = File.createTempFile("tasks", ".csv");
        FileBackedTaskManager manager = new FileBackedTaskManager(file);

        manager.createTask(new Task("Задача", "Описание"));
        // manager.getTaskById(task.getId());

        FileBackedTaskManager loaded = FileBackedTaskManager.loadFromFile(file);

        assertTrue(loaded.getHistory().isEmpty());
    }
}