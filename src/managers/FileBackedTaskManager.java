package managers;

import interfaces.HistoryManager;
import interfaces.TaskManager;
import models.*;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FileBackedTaskManager extends InMemoryTaskManager implements TaskManager {

    private final File file;

    public FileBackedTaskManager(File file) {
        this.file = file;
    }

    // Сохранение задачи в строку
    public static String toString(Task task) {
        TaskType type = TaskType.TASK; // По умолчанию обычная задача
        String epicId = "";

        if (task instanceof SubTask subTask) {
            type = TaskType.SUBTASK;
            epicId = String.valueOf(subTask.getEpicId());
        } else if (task instanceof Epic epic) {
            type = TaskType.EPIC;
        }

        String duration = "";
        if (task.getDuration() != null) {
            duration = String.valueOf(task.getDuration().toMinutes());
        }

        String startTime = "";
        if (task.getStartTime() != null) {
            startTime = task.getStartTime().toString();
        }

        return task.getId() + "," + type + "," + task.getName() + "," + task.getStatus()
                + "," + task.getDescription() + "," + epicId + "," + duration + "," + startTime;
    }

    // Создания задачи из строки
    public static Task fromString(String value) {
        String[] fields = value.split(",", -1); // -1 чтобы пустое место тоже сохранял

        int id = Integer.parseInt(fields[0]);
        TaskType type = TaskType.valueOf(fields[1]);
        String name = fields[2];
        TaskStatus status = TaskStatus.valueOf(fields[3]);
        String description = fields[4];

        Duration duration = null;
        if (fields.length > 6 && !fields[6].isEmpty()) {
            duration = Duration.ofMinutes(Integer.parseInt(fields[6]));
        }

        LocalDateTime startTime = null;
        if (fields.length > 7 && !fields[7].isEmpty()) {
            startTime = LocalDateTime.parse(fields[7]);
        }

        Task task = switch (type) {
            case TASK -> new Task(name, description, id, status);
            case EPIC -> new Epic(name, description, id, status);
            case SUBTASK -> {
                // yield показывает, что конкретно должен вернуть case
                int epicId = Integer.parseInt(fields[5]);
                yield new SubTask(name, description, id, status, epicId);
            }
        };

        task.setDuration(duration);
        task.setStartTime(startTime);
        return task;
    }

    // Сохранение менеджера истории в файл
    public static String toString(HistoryManager manager) {
        List<Task> history = manager.getHistory();
        if (history.isEmpty()) {
            return "";
        }

        String result = "";
        for (int i = 0; i < history.size(); i++) {
            result += history.get(i).getId();
            if (i < history.size() - 1) {
                result += ",";
            }
        }
        return result;
    }

    // Восстановление менеджера истории из файла
    public static List<Integer> historyFromString(String value) {
        List<Integer> ids = new ArrayList<>();

        // Строка не существует или строка пустая
        if (value == null || value.isEmpty()) {
            return ids;
        }

        String[] parts = value.split(",");
        for (String part : parts) {
            ids.add(Integer.parseInt(part));
        }
        return ids;
    }

    // Восстановление данных менеджера из файла при запуске приложения
    public static FileBackedTaskManager loadFromFile(File file) {
        FileBackedTaskManager manager = new FileBackedTaskManager(file);

        // До пустой строки
        try {
            String content = Files.readString(Path.of(file.getPath()));
            String[] lines = content.split("\n");

            int i = 1;

            // isBlank() - не пустая и не состоит из пробела
            while (i < lines.length && !lines[i].isBlank()) {
                Task task = fromString(lines[i]);

                if (task instanceof Epic epic) {
                    manager.epics.put(task.getId(), epic);
                } else if (task instanceof SubTask subTask) {
                    manager.subTasks.put(subTask.getId(), subTask);

                    Epic epic = manager.epics.get(subTask.getEpicId());
                    if (epic != null) {
                        epic.addSubtaskId(subTask.getId());
                    }
                } else {
                    manager.tasks.put(task.getId(), task);
                }

                // По лр только задачи и подзадачи добавляем
                if (!(task instanceof Epic)) {
                    manager.prioritizedTasks.add(task);
                    manager.markSlotsAsBusy(task);
                }

                if (task.getId() >= manager.idCounter) {
                    manager.idCounter = task.getId() + 1;
                }

                i++;
            }

            // Пропускаем пустую строку
            i++;

            // Восстановление истории
            if (i < lines.length && !lines[i].isBlank()) {
                List<Integer> historyIds = historyFromString(lines[i]);

                // Для каждого id ищем свое хранилище
                for (Integer id : historyIds) {
                    Task task = null;

                    if (manager.tasks.containsKey(id)) {
                        task = manager.tasks.get(id);

                    } else if (manager.epics.containsKey(id)) {
                        task = manager.epics.get(id);

                    } else if (manager.subTasks.containsKey(id)) {
                        task = manager.subTasks.get(id);
                    }

                    // Если нашли - добавляем в историю
                    if (task != null) {
                        manager.historyManager.add(task);
                    }
                }
            }
        } catch (IOException e) {
            throw new ManagerSaveException("Ошибка при загрузке из файла", e);
        }

        return manager;
    }


    // Сохранение в файл
    private void save() {
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("id,type,name,status,description,epic\n");

            for (Task task : getAllTasks()) {
                writer.write(toString(task) + "\n");
            }

            for (Epic epic : getAllEpics()) {
                writer.write(toString(epic) + "\n");
            }

            for (SubTask subTask : getAllSubTasks()) {
                writer.write(toString(subTask) + "\n");
            }

            writer.write("\n");

            //protected - дает доступ к полю (наследника)historyManager
            writer.write(toString(historyManager));
        } catch (IOException e) {
            throw new ManagerSaveException("Ошибка при сохранении в файл", e);
        }
    }

    @Override
    public Task getTaskById(int id) {
        Task task = super.getTaskById(id);
        save();
        return task;
    }

    @Override
    public Epic getEpicById(int id) {
        Epic epic = super.getEpicById(id);
        save();
        return epic;
    }

    @Override
    public SubTask getSubTaskById(int id) {
        SubTask subTask = super.getSubTaskById(id);
        save();
        return subTask;
    }

    @Override
    public Task createTask(Task task) {
        Task created = super.createTask(task);
        save();
        return created;
    }

    @Override
    public Epic createEpic(Epic epic) {
        Epic created = super.createEpic(epic);
        save();
        return created;
    }

    @Override
    public SubTask createSubTask(SubTask subTask) {
        SubTask created = super.createSubTask(subTask);
        save();
        return created;
    }

    @Override
    public void updateTask(Task task) {
        super.updateTask(task);
        save();
    }

    @Override
    public void updateEpic(Epic epic) {
        super.updateEpic(epic);
        save();
    }

    @Override
    public void updateSubTask(SubTask subTask) {
        super.updateSubTask(subTask);
        save();
    }

    @Override
    public void deleteAllTasks() {
        super.deleteAllTasks();
        save();
    }

    @Override
    public void deleteAllEpics() {
        super.deleteAllEpics();
        save();
    }

    @Override
    public void deleteAllSubTasks() {
        super.deleteAllSubTasks();
        save();
    }

    @Override
    public void deleteTaskById(int id) {
        super.deleteTaskById(id);
        save();
    }

    @Override
    public void deleteEpicById(int id) {
        super.deleteEpicById(id);
        save();
    }

    @Override
    public void deleteSubTaskById(int id) {
        super.deleteSubTaskById(id);
        save();
    }
}
