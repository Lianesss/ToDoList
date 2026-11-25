import managers.FileBackedTaskManager;
import models.Epic;
import models.SubTask;
import models.Task;

import java.io.File;

public class Main {
    public static void main(String[] args) {
        File file = new File("tasks.csv");
        FileBackedTaskManager manager = new FileBackedTaskManager(file);

        Task task1 = manager.createTask(new Task("Купить молоко", "Описание 1"));
        Task task2 = manager.createTask(new Task("Погулять", "Описание 2"));

        Epic epic = manager.createEpic(new Epic("Переезд", "Описание эпика"));

        SubTask sub1 = manager.createSubTask(new SubTask("Собрать коробки", "Описание", epic.getId()));
        SubTask sub2 = manager.createSubTask(new SubTask("Упаковать вещи", "Описание", epic.getId()));

        manager.getTaskById(task1.getId());
        manager.getEpicById(epic.getId());
        manager.getSubTaskById(sub1.getId());
        manager.getTaskById(task2.getId());

        System.out.println("История до сохранения: " + manager.getHistory());

        FileBackedTaskManager manager2 = FileBackedTaskManager.loadFromFile(file);

        System.out.println("\n=== После загрузки из файла ===");
        System.out.println("Задачи: " + manager2.getAllTasks());
        System.out.println("Эпики: " + manager2.getAllEpics());
        System.out.println("Подзадачи: " + manager2.getAllSubTasks());
        System.out.println("История: " + manager2.getHistory());
    }
}