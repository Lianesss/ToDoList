package tests;

import interfaces.TaskManager;
import models.Epic;
import models.SubTask;
import models.Task;
import models.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

//abstract - заготовка для наследников(наследники должны будут реализовывать)
abstract class TaskManagerTest {
    protected TaskManager manager;

    protected abstract TaskManager createManager() throws IOException;

    @BeforeEach
    void setUp() throws IOException {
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
    // a. Стандартное поведение
    @Test
    void shouldCreateAndGetSubTask() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        SubTask subTask = manager.createSubTask(new SubTask("Подзадача", "Описание", epic.getId()));
        assertNotNull(subTask);
        assertEquals(subTask, manager.getSubTaskById(subTask.getId()));
    }

    @Test
    void shouldUpdateSubTask() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        SubTask subTask = manager.createSubTask(new SubTask("Подзадача", "Описание", epic.getId()));
        subTask.setName("Новая подзадача");
        subTask.setStatus(TaskStatus.DONE);
        manager.updateSubTask(subTask);

        SubTask updated = manager.getSubTaskById(subTask.getId());
        assertEquals("Новая подзадача", updated.getName());
        assertEquals(TaskStatus.DONE, updated.getStatus());
    }

    @Test
    void shouldDeleteSubTaskById() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        SubTask subTask = manager.createSubTask(new SubTask("Подзадача", "Описание", epic.getId()));
        manager.deleteSubTaskById(subTask.getId());
        assertNull(manager.getSubTaskById(subTask.getId()));
    }

    @Test
    void shouldDeleteAllSubTasks() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        manager.createSubTask(new SubTask("Подзадача 1", "Описание", epic.getId()));
        manager.createSubTask(new SubTask("Подзадача 2", "Описание", epic.getId()));
        manager.deleteAllSubTasks();
        assertTrue(manager.getAllSubTasks().isEmpty());
    }

    @Test
    void shouldGetSubTasksOfEpic() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        SubTask sub1 = manager.createSubTask(new SubTask("Подзадача 1", "Описание", epic.getId()));
        SubTask sub2 = manager.createSubTask(new SubTask("Подзадача 2", "Описание", epic.getId()));

        List<SubTask> subTasks = manager.getSubTaskOfEpic(epic.getId());
        assertEquals(2, subTasks.size());
        assertTrue(subTasks.contains(sub1));
        assertTrue(subTasks.contains(sub2));
    }

    // Пустой список
    @Test
    void shouldReturnEmptyListWhenNoSubTasks() {
        assertTrue(manager.getAllSubTasks().isEmpty());
    }

    @Test
    void shouldReturnEmptyListForEpicWithoutSubTasks() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));
        assertTrue(manager.getSubTaskOfEpic(epic.getId()).isEmpty());
    }

    // Несуществующий идентификатор
    @Test
    void shouldReturnNullForNonExistentSubTask() {
        assertNull(manager.getSubTaskById(-1));
        assertNull(manager.getSubTaskById(0));
        assertNull(manager.getSubTaskById(9999));
    }

    @Test
    void shouldReturnEmptyListForNonExistentEpicSubTasks() {
        assertTrue(manager.getSubTaskOfEpic(999).isEmpty());
    }

    // 6. History
    // Стандартное поведение
    @Test
    void shouldAddToHistoryWhenGetById() {
        Task task = manager.createTask(new Task("Задача", "Описание"));
        manager.getTaskById(task.getId());

        List<Task> history = manager.getHistory();
        assertEquals(1, history.size());
        assertEquals(task, history.get(0));
    }

    // 7. Продолжительность и время старта
    @Test
    void shouldSaveAndGetTaskDurationAndStartTime() {
        Task task = new Task("Задача", "Описание");
        task.setDuration(Duration.ofMinutes(60));
        task.setStartTime(LocalDateTime.of(2026, 12, 20, 10, 0));

        Task created = manager.createTask(task);

        assertEquals(Duration.ofMinutes(60), created.getDuration());
        assertEquals(LocalDateTime.of(2026, 12, 20, 10, 0), created.getStartTime());
        assertEquals(LocalDateTime.of(2026, 12, 20, 11, 0), created.getEndTime());
    }

    @Test
    void shouldCalculateEpicTimeFromSubtasks() {
        Epic epic = manager.createEpic(new Epic("Эпик", "Описание"));

        SubTask sub1 = new SubTask("Подзадача 1", "Описание", epic.getId());
        sub1.setDuration(Duration.ofMinutes(30));
        sub1.setStartTime(LocalDateTime.of(2026, 12, 20, 11, 0));
        manager.createSubTask(sub1);

        SubTask sub2 = new SubTask("Подзадача 2", "Описание", epic.getId());
        sub2.setDuration(Duration.ofMinutes(45));
        sub2.setStartTime(LocalDateTime.of(2026, 12, 20, 10, 0));
        manager.createSubTask(sub2);

        Epic savedEpic = manager.getEpicById(epic.getId());

        assertEquals(Duration.ofMinutes(75), savedEpic.getDuration());
        assertEquals(LocalDateTime.of(2026, 12, 20, 10, 0), savedEpic.getStartTime());
    }

    // 8. Сортировка по startTime
    @Test
    void shouldSortTasksByStartTime() {
        Task task1 = new Task("Задача 1", "Описание");
        task1.setStartTime(LocalDateTime.of(2026, 12, 20, 12, 0));
        manager.createTask(task1);

        Task task2 = new Task("Задача 2", "Описание");
        task2.setStartTime(LocalDateTime.of(2026, 12, 20, 10, 0));
        manager.createTask(task2);

        List<Task> prioritized = manager.getPrioritizedTasks();

        assertEquals(task2, prioritized.get(0));
        assertEquals(task1, prioritized.get(1));
    }

    // Без startTime в конец
    @Test
    void shouldPutTasksWithoutStartTimeAtTheEnd() {
        Task taskWithoutTime = new Task("Без времени", "Описание");
        manager.createTask(taskWithoutTime);

        Task taskWithTime = new Task("С временем", "Описание");
        taskWithTime.setStartTime(LocalDateTime.of(2026, 12, 20, 10, 0));
        manager.createTask(taskWithTime);

        List<Task> prioritized = manager.getPrioritizedTasks();

        assertEquals(taskWithTime, prioritized.get(0));
        assertEquals(taskWithoutTime, prioritized.get(1));
    }

    // Список пустой
    @Test
    void shouldReturnEmptyPrioritizedListWhenNoTasks() {
        assertTrue(manager.getPrioritizedTasks().isEmpty());
    }

    // 9. Тесты пересечения
    @Test
    void shouldNotCreateTaskIfTimeOverlaps() {
        Task task1 = new Task("Задача 1", "Описание");
        task1.setStartTime(LocalDateTime.of(2026, 12, 20, 10, 0));
        task1.setDuration(Duration.ofMinutes(60));
        manager.createTask(task1);

        Task task2 = new Task("Задача 2", "Описание");
        task2.setStartTime(LocalDateTime.of(2026, 12, 20, 10, 30));
        task2.setDuration(Duration.ofMinutes(60));

        Task created = manager.createTask(task2);

        // assertNotNull(created);
        assertNull(created); // не должна создаться
    }

    @Test
    void shouldCreateTaskIfNoTimeOverlap() {
        Task task1 = new Task("Задача 1", "Описание");
        task1.setStartTime(LocalDateTime.of(2026, 12, 20, 10, 0));
        task1.setDuration(Duration.ofMinutes(60));
        manager.createTask(task1);

        Task task2 = new Task("Задача 2", "Описание");
        task2.setStartTime(LocalDateTime.of(2026, 12, 20, 11, 0));
        task2.setDuration(Duration.ofMinutes(60));

        Task created = manager.createTask(task2);

        assertNotNull(created); // должна создаться
    }
}
