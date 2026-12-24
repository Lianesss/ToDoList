import managers.FileBackedTaskManager;
import models.Epic;
import models.SubTask;
import models.Task;
import server.HttpTaskServer;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;

public class Main {
    public static void main(String[] args) throws IOException {
        File file = new File("tasks.csv");
        FileBackedTaskManager manager = new FileBackedTaskManager(file);

        Task task1 = manager.createTask(new Task("таск 1", "Описание 1"));
        task1.setStartTime(LocalDateTime.of(2026, 12, 21, 10, 0));
        task1.setDuration(Duration.ofMinutes(60));
        task1 = manager.createTask(task1);

        Task task2 = manager.createTask(new Task("таск 2", "Описание 2"));
        task2.setStartTime(LocalDateTime.of(2026, 12, 21, 12, 0));
        task2.setDuration(Duration.ofMinutes(30));
        task2 = manager.createTask(task2);

        Task overlapping = new Task("Пересекающаяся", "Не должна создаться");
        overlapping.setStartTime(LocalDateTime.of(2026, 12, 21, 10, 30));
        overlapping.setDuration(Duration.ofMinutes(60));
        Task result = manager.createTask(overlapping);
        System.out.println("Пересекающаяся задача создана? " + (result != null));

        Epic epic = manager.createEpic(new Epic("эпик", "Описание эпика"));

        SubTask sub1 = manager.createSubTask(new SubTask("сабтаск 1", "Описание 1", epic.getId()));
        sub1.setStartTime(LocalDateTime.of(2026, 12, 21, 14, 0));
        sub1.setDuration(Duration.ofMinutes(45));
        sub1 = manager.createSubTask(sub1);

        SubTask sub2 = manager.createSubTask(new SubTask("сабтаск 2", "Описание 2", epic.getId()));
        sub2.setStartTime(LocalDateTime.of(2026, 12, 21, 15, 0));
        sub2.setDuration(Duration.ofMinutes(30));
        sub2 = manager.createSubTask(sub2);

        manager.getTaskById(task1.getId());
        manager.getEpicById(epic.getId());
        manager.getSubTaskById(sub1.getId());

        System.out.println("\nПриоритетный список:");
        manager.getPrioritizedTasks().forEach(t -> System.out.println(t.getName() + " — " + t.getStartTime()));
        System.out.println("\nЭпик время: " + epic.getStartTime() + " длительность: " + epic.getDuration());

        System.out.println("История до сохранения: " + manager.getHistory());

        FileBackedTaskManager manager2 = FileBackedTaskManager.loadFromFile(file);

        System.out.println("\n--- После загрузки из файла ---");
        System.out.println("Задачи: " + manager2.getAllTasks());
        System.out.println("Приоритетный список после загрузки:");
        manager2.getPrioritizedTasks().forEach(t -> System.out.println(t.getName() + " — " + t.getStartTime()));


        HttpTaskServer server = new HttpTaskServer();
        server.start();
    }
}