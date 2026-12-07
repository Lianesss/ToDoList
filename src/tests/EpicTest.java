package tests;

import managers.InMemoryTaskManager;
import models.Epic;
import models.SubTask;
import models.TaskStatus;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EpicTest {
    private InMemoryTaskManager manager;
    private Epic epic;

    @BeforeEach
    void setUp() {
        manager = new InMemoryTaskManager();
        epic = manager.createEpic(new Epic("Эпик", "Описание эпика"));
    }

    // empty
    @Test
    void shouldBeNewWhenNoSubtasks() {
        Assertions.assertEquals(TaskStatus.NEW, epic.getStatus());
    }

    // All SubTask with status new
    @Test
    void shouldBeNewWhenAllSubtasksNew() {
        SubTask sub1 = manager.createSubTask(new SubTask("Подзадача 1", "Описание", epic.getId()));
        SubTask sub2 = manager.createSubTask(new SubTask("Подзадача 2", "Описание", epic.getId()));

        assertEquals(TaskStatus.NEW, epic.getStatus());
        assertEquals(TaskStatus.NEW, sub1.getStatus());
        assertEquals(TaskStatus.NEW, sub2.getStatus());

    }

    //All SubTask with status Done
    @Test
    void shouldBeNewWhenAllSubtasksDone() {
        SubTask sub1 = manager.createSubTask(new SubTask("Подзадача 1", "Описание", epic.getId()));
        SubTask sub2 = manager.createSubTask(new SubTask("Подзадача 2", "Описание", epic.getId()));

        sub1.setStatus(TaskStatus.DONE);
        sub2.setStatus(TaskStatus.DONE);

        manager.updateTask(sub1);
        manager.updateTask(sub2);

        assertEquals(TaskStatus.DONE, epic.getStatus());
    }
}