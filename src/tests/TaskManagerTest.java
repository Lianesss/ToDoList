package tests;

import interfaces.TaskManager;
import models.Epic;
import models.SubTask;
import models.Task;
import models.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

//abstract - заготовка для наследников(наследники должны будут реализовывать)
abstract class TaskManagerTest {
    protected TaskManager manager;

    protected abstract TaskManager createManager();

    @BeforeEach
    void setUp() {
        manager = createManager();
    }

    // 1. Проверка наличия эпика
    // Если эпик есть — подзадача создаётся
    @Test
    void shouldCreateSubTaskWithExistingEpic() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        SubTask subTask = manager.createSubTask(new SubTask("Подзадача", "Описание", epic.getId()));

        assertNotNull(subTask);
        assertEquals(epic.getId(), subTask.getEpicId());
    }

    // Если эпика нет — подзадача не создаётся
    @Test
    void shouldNotCreateSubTaskWithoutEpic() {
        SubTask subTask = manager.createSubTask(new SubTask("Подзадача", "Описание", 999));
        assertNull(subTask);
    }

    // 2. Расчет статусов эпика
    @Test
    void shouldEpicStatusBeNewWhenNoSubtasks() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        assertEquals(TaskStatus.NEW, epic.getStatus());
    }


    @Test
    void shouldEpicStatusBeNewWhenAllSubtasksNew() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        manager.createSubTask(new SubTask("Подзадача 1", "Описание 1", epic.getId()));
        manager.createSubTask(new SubTask("Подзадача 2", "Описание 2", epic.getId()));

        assertEquals(TaskStatus.NEW, epic.getStatus());
    }

    @Test
    void shouldEpicStatusBeDoneWhenAllSubTasksDone() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        SubTask sub1 = manager.createSubTask(new SubTask("Подзадача 1", "Описание 1", epic.getId()));
        SubTask sub2 = manager.createSubTask(new SubTask("Подзадача 2", "Описание 2", epic.getId()));

        sub1.setStatus(TaskStatus.DONE);
        sub2.setStatus(TaskStatus.DONE);

        manager.updateSubTask(sub1);
        manager.updateSubTask(sub2);
        assertEquals(TaskStatus.DONE, epic.getStatus());
    }

    @Test
    void shouldEpicStatusBeInProgressWhenMixedStatuses() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        SubTask sub1 = manager.createSubTask(new SubTask("Подзадача 1", "Описание 1", epic.getId()));
        manager.createSubTask(new SubTask("Подзадача 2", "Описание 2", epic.getId()));

        sub1.setStatus(TaskStatus.DONE);
        manager.updateSubTask(sub1);

        assertEquals(TaskStatus.IN_PROGRESS, epic.getStatus());
    }

    // 3. Tasks
    // Стандартные поведения
    @Test
    void shouldCreateAndGetTask() {
        Task task = manager.createTask(new Task("Задача", "Описание"));
        assertNotNull(task);
        assertEquals(task, manager.getTaskById(task.getId()));
    }

    @Test
    void shouldUpdateTask() {
        Task task = manager.createTask(new Task("Задача", "Описание"));
        task.setName("Новое имя");
        task.setStatus(TaskStatus.IN_PROGRESS);
        manager.updateTask(task);

        Task updated = manager.getTaskById(task.getId());
        assertEquals("Новое имя", updated.getName());
        assertEquals(TaskStatus.IN_PROGRESS, updated.getStatus());
    }

    @Test
    void shouldDeleteTaskById() {
        Task task = manager.createTask(new Task("Задача", "Описание"));
        manager.deleteTaskById(task.getId());
        assertNull(manager.getTaskById(task.getId()));
    }

    @Test
    void shouldDeleteAllTasks() {
        manager.createTask(new Task("Задача 1", "Описание 1"));
        manager.createTask(new Task("Задача 2", "Описание 2"));
        manager.deleteAllTasks();
        assertTrue(manager.getAllTasks().isEmpty());
    }

    // Пустой список
    @Test
    void shouldReturnEmptyListWhenNoTasks() {
        assertTrue(manager.getAllTasks().isEmpty());
    }

    // Несуществующий id
    @Test
    void shouldReturnNullForNonExistentTask() {
        Task task = manager.createTask(new Task("Задача", "Описание"));
        assertNull(manager.getTaskById(-1));
        assertNull(manager.getTaskById(0));
        assertNull(manager.getTaskById(9999));
    }

    // 4. Epic
    // Стандартные поведения
    @Test
    void shouldCreateAndGetEpic() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        assertNotNull(epic);
        assertEquals(epic, manager.getEpicById(epic.getId()));
    }

    @Test
    void shouldUpdateEpic() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        epic.setName("Новое имя");
        epic.setDescription("Новое описание");
        epic.setStatus(TaskStatus.IN_PROGRESS);

        manager.updateEpic(epic);
        Epic updated = manager.getEpicById(epic.getId());
        assertEquals("Новое имя", updated.getName());
        assertEquals(TaskStatus.IN_PROGRESS, updated.getStatus());
        assertEquals("Новое описание", updated.getDescription());
    }

    @Test
    void shouldDeleteEpicById() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        manager.deleteEpicById(epic.getId());
        assertNull(manager.getEpicById(epic.getId()));
    }

    @Test
    void shouldDeleteAllEpics() {
        manager.createEpic(new Epic("Эпик 1", "Описание 1"));
        manager.createEpic(new Epic("Эпик 2", "Описание 2"));
        manager.createEpic(new Epic("Эпик 3", "Описание 3"));

        manager.deleteAllEpics();
        assertTrue(manager.getAllEpics().isEmpty());
    }

    // Пустой список
    @Test
    void shouldReturnEmptyListWhenNoEpics() {
        assertTrue(manager.getAllEpics().isEmpty());
    }

    // Несуществующий id
    @Test
    void shouldReturnNullForNonExistence() {
        assertNull(manager.getEpicById(-1));
        assertNull(manager.getEpicById(0));
        assertNull(manager.getEpicById(9999));
    }

    // 5. SubTasks
    

}
