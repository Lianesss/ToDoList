package tests;

import interfaces.TaskManager;
import managers.InMemoryTaskManager;
import models.Epic;
import models.SubTask;
import models.Task;
import models.TaskStatus;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryTaskManagerTest extends TaskManagerTest {

    @Override
    protected TaskManager createManager() {
        return new InMemoryTaskManager();
    }

    @Test
    void shouldFilterTasksWithPredicate() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Task t1 = m.createTask(new Task("Задача 1", "Описание 1"));
        Task t2 = m.createTask(new Task("Задача 2", "Описание 2"));
        t2.setStatus(TaskStatus.DONE);
        m.updateTask(t2);

        List<Task> doneTasks = m.filterTasks(task -> task.getStatus() == TaskStatus.DONE);
        assertEquals(1, doneTasks.size());
        assertEquals(t2.getId(), doneTasks.get(0).getId());
    }

    @Test
    void shouldMapTasksWithFunction() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        m.createTask(new Task("Купить поесть", "Описание 1"));
        m.createTask(new Task("Сдать ЛР", "Описание 2"));

        List<String> names = m.mapTasks(Task::getName);
        assertEquals(2, names.size());
        assertTrue(names.contains("Купить поесть"));
        assertTrue(names.contains("Сдать ЛР"));
    }

    @Test
    void shouldProcessTasksWithPredicateAndConsumer() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Task t1 = m.createTask(new Task("Задача 1", "Описание 1"));
        Task t2 = m.createTask(new Task("Задача 2", "Описание 2"));
        t2.setStatus(TaskStatus.IN_PROGRESS);
        m.updateTask(t2);

        m.processTasks(
                task -> task.getStatus() == TaskStatus.NEW,
                task -> task.setStatus(TaskStatus.DONE)
        );

        assertEquals(TaskStatus.DONE, m.getTaskById(t1.getId()).getStatus());
        assertEquals(TaskStatus.IN_PROGRESS, m.getTaskById(t2.getId()).getStatus());
    }

    @Test
    void shouldReturnTasksByStatus() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        m.createTask(new Task("T1", "D1"));
        Task t2 = m.createTask(new Task("T2", "D2"));
        t2.setStatus(TaskStatus.IN_PROGRESS);
        m.updateTask(t2);

        List<Task> newTasks = m.getTasksByStatus(TaskStatus.NEW);
        assertEquals(1, newTasks.size());
        assertEquals("T1", newTasks.get(0).getName());
    }

    @Test
    void shouldReturnEpicsWithSubtasksGreaterOrEqualToNumber() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Epic e1 = m.createEpic(new Epic("Эпик 1", "D"));
        Epic e2 = m.createEpic(new Epic("Эпик 2", "D"));
        m.createSubTask(new SubTask("S1", "D", e1.getId()));
        m.createSubTask(new SubTask("S2", "D", e1.getId()));
        m.createSubTask(new SubTask("S3", "D", e2.getId()));

        List<Epic> result = m.getEpicsWithSubtasksGreaterOrEqualToNumber(2);
        assertEquals(1, result.size());
        assertEquals(e1.getId(), result.get(0).getId());
    }

    @Test
    void shouldCalculateTotalDurationInMinutes() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Task t1 = new Task("T1", "D1");
        t1.setDuration(Duration.ofMinutes(30));
        m.createTask(t1);

        Epic e = m.createEpic(new Epic("E1", "D"));
        SubTask s1 = new SubTask("S1", "D", e.getId());
        s1.setDuration(Duration.ofMinutes(45));
        m.createSubTask(s1);

        assertEquals(75L, m.getTotalDurationInMinutes());
    }

    @Test
    void shouldGroupTasksByStatus() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        m.createTask(new Task("T1", "D1"));
        Task t2 = m.createTask(new Task("T2", "D2"));
        t2.setStatus(TaskStatus.DONE);
        m.updateTask(t2);

        Map<TaskStatus, List<Task>> grouped = m.groupTasksByStatus();
        assertEquals(1, grouped.get(TaskStatus.NEW).size());
        assertEquals(1, grouped.get(TaskStatus.DONE).size());
    }

    @Test
    void shouldReturnLongestTask() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Task t1 = new Task("Короткая", "D1");
        t1.setDuration(Duration.ofMinutes(15));
        m.createTask(t1);

        Task t2 = new Task("Длинная", "D2");
        t2.setDuration(Duration.ofMinutes(120));
        m.createTask(t2);

        Optional<Task> longest = m.getLongestTask();
        assertTrue(longest.isPresent());
        assertEquals("Длинная", longest.get().getName());
    }

    @Test
    void shouldReturnAllTaskNamesJoined() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        m.createTask(new Task("A", "D1"));
        m.createTask(new Task("B", "D2"));

        String names = m.getAllTaskNames();
        assertTrue(names.equals("A, B") || names.equals("B, A"));
    }

    @Test
    void shouldCheckIfAllEpicSubtasksAreDone() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Epic e = m.createEpic(new Epic("E", "D"));
        SubTask s1 = m.createSubTask(new SubTask("S1", "D", e.getId()));
        SubTask s2 = m.createSubTask(new SubTask("S2", "D", e.getId()));

        assertFalse(m.areAllEpicSubtasksDone(e.getId()));

        s1.setStatus(TaskStatus.DONE);
        m.updateSubTask(s1);
        assertFalse(m.areAllEpicSubtasksDone(e.getId()));

        s2.setStatus(TaskStatus.DONE);
        m.updateSubTask(s2);
        assertTrue(m.areAllEpicSubtasksDone(e.getId()));
    }

    @Test
    void shouldReturnTasksAndSubtasksWithoutStartTime() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Task t1 = new Task("С временем", "D1");
        t1.setStartTime(LocalDateTime.of(2026, 12, 24, 10, 0));
        t1.setDuration(Duration.ofMinutes(30));
        m.createTask(t1);

        Task t2 = m.createTask(new Task("Без времени", "D2"));

        Epic e = m.createEpic(new Epic("E", "D"));
        SubTask s1 = m.createSubTask(new SubTask("Сабтаск без времени", "D", e.getId()));

        List<Task> withoutStart = m.getTasksAndSubtasksWithoutStartTime();
        assertEquals(2, withoutStart.size());
        assertTrue(withoutStart.contains(t2));
        assertTrue(withoutStart.contains(s1));
    }

    @Test
    void shouldCalculateAverageDoneSubtasksDurationInMinutes() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Epic e = m.createEpic(new Epic("E", "D"));

        SubTask s1 = new SubTask("S1", "D", e.getId());
        s1.setDuration(Duration.ofMinutes(20));
        s1 = m.createSubTask(s1);
        s1.setStatus(TaskStatus.DONE);
        m.updateSubTask(s1);

        SubTask s2 = new SubTask("S2", "D", e.getId());
        s2.setDuration(Duration.ofMinutes(40));
        s2 = m.createSubTask(s2);
        s2.setStatus(TaskStatus.DONE);
        m.updateSubTask(s2);

        SubTask s3 = new SubTask("S3", "D", e.getId());
        s3.setDuration(Duration.ofMinutes(100));
        m.createSubTask(s3);

        assertEquals(30.0, m.getAverageDoneSubtasksDurationInMinutes(), 0.001);
    }

    @Test
    void shouldPartitionTasksByStartTime() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Task t1 = new Task("С временем", "D1");
        t1.setStartTime(LocalDateTime.of(2026, 12, 24, 12, 0));
        t1.setDuration(Duration.ofMinutes(30));
        m.createTask(t1);

        m.createTask(new Task("Без времени", "D2"));

        Map<Boolean, List<Task>> partitioned = m.partitionTasksByStartTime();
        assertEquals(1, partitioned.get(true).size());
        assertEquals(1, partitioned.get(false).size());
    }

    @Test
    void shouldReturnAllEpicsSubtasksByStatus() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        Epic e1 = m.createEpic(new Epic("E1", "D"));
        Epic e2 = m.createEpic(new Epic("E2", "D"));

        SubTask s1 = m.createSubTask(new SubTask("S1", "D", e1.getId()));
        s1.setStatus(TaskStatus.DONE);
        m.updateSubTask(s1);

        m.createSubTask(new SubTask("S2", "D", e1.getId()));

        SubTask s3 = m.createSubTask(new SubTask("S3", "D", e2.getId()));
        s3.setStatus(TaskStatus.DONE);
        m.updateSubTask(s3);

        List<SubTask> doneSubs = m.getAllEpicsSubtasksByStatus(TaskStatus.DONE);
        assertEquals(2, doneSubs.size());
    }

    @Test
    void shouldReturnAllTasksAndSubtasksWithoutEpics() {
        InMemoryTaskManager m = new InMemoryTaskManager();
        m.createTask(new Task("T1", "D"));
        Epic e = m.createEpic(new Epic("E1", "D"));
        m.createSubTask(new SubTask("S1", "D", e.getId()));

        List<Task> all = m.getAllTasksAndSubtasks();
        assertEquals(2, all.size());
        assertTrue(all.stream().noneMatch(t -> t instanceof Epic));
    }
}
