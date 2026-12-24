package managers;

import interfaces.HistoryManager;
import interfaces.TaskManager;
import models.Epic;
import models.SubTask;
import models.Task;
import models.TaskStatus;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class InMemoryTaskManager implements TaskManager {

    protected final HistoryManager historyManager = Managers.getDefaultHistory();

    protected final Map<Integer, Epic> epics = new HashMap<>();
    protected final Map<Integer, Task> tasks = new HashMap<>();
    protected final Map<Integer, SubTask> subTasks = new HashMap<>();

    protected final Set<Task> prioritizedTasks = new TreeSet<>(
            // Перегруженная версия метода comparing(какое сравнение, правило сравнения сравнений)
            // Comparator.nullsLast - если null в конец
            Comparator.comparing(Task::getStartTime, Comparator.nullsLast(LocalDateTime::compareTo))
                    .thenComparing(Task::getId) // если одинаковые по id
    );

    private final Set<LocalDateTime> busySlots = new HashSet<>();

    protected int idCounter = 1;

    private int generateId() {
        return idCounter++;
    }

    @Override
    public List<Task> getAllTasks() {
        return new ArrayList<>(tasks.values());
    }

    @Override
    public List<Epic> getAllEpics() {
        return new ArrayList<>(epics.values());
    }

    @Override
    public List<SubTask> getAllSubTasks() {
        return new ArrayList<>(subTasks.values());
    }

    @Override
    public Task getTaskById(int id) {
        Task task = tasks.get(id);
        if (task != null) {
            historyManager.add(task);
        }
        return task;
    }

    @Override
    public Epic getEpicById(int id) {
        Epic epic = epics.get(id);
        if (epic != null) {
            historyManager.add(epic);
        }
        return epic;
    }

    @Override
    public SubTask getSubTaskById(int id) {
        SubTask subTask = subTasks.get(id);
        if (subTask != null) {
            historyManager.add(subTask);
        }
        return subTask;
    }

    @Override
    public Task createTask(Task task) {
        if (hasTimeOverlap(task)) {
            return null;
        }

        int newId = generateId();
        task.setId(newId);
        tasks.put(newId, task);
        prioritizedTasks.add(task);
        markSlotsAsBusy(task);
        return task;
    }

    @Override
    public Epic createEpic(Epic epic) {
        int newId = generateId();
        epic.setId(newId);
        epics.put(newId, epic);
        return epic;
    }

    @Override
    public SubTask createSubTask(SubTask subTask) {
        if (hasTimeOverlap(subTask)) {
            return null;
        }

        Epic epic = epics.get(subTask.getEpicId());
        if (epic == null) {
            return null;
        }

        int newId = generateId();
        subTask.setId(newId);

        subTasks.put(newId, subTask);
        epic.addSubtaskId(newId);

        updateEpicStatus(epic);
        updateEpicTime(epic);
        prioritizedTasks.add(subTask);
        markSlotsAsBusy(subTask);
        return subTask;
    }

    private void updateEpicStatus(Epic epic) {
        List<Integer> subTasksIds = epic.getSubtaskIds();

        boolean allNew = true;
        boolean allDone = true;

        if (subTasksIds.isEmpty()) {
            epic.setStatus(TaskStatus.NEW);
            return;
        }

        for (Integer id : subTasksIds) {
            SubTask subTask = subTasks.get(id);
            if (subTask == null) continue;

            TaskStatus status = subTask.getStatus();

            if (status != TaskStatus.NEW) {
                allNew = false;
            }

            if (status != TaskStatus.DONE) {
                allDone = false;
            }
        }

        if (allNew) {
            epic.setStatus(TaskStatus.NEW);
        } else if (allDone) {
            epic.setStatus(TaskStatus.DONE);
        } else {
            epic.setStatus(TaskStatus.IN_PROGRESS);
        }
    }

    private void updateEpicTime(Epic epic) {
        List<SubTask> subTasks = getSubTaskOfEpic(epic.getId());

        if (subTasks.isEmpty()) {
            epic.setDuration(Duration.ZERO);
            epic.setStartTime(null);
            return;
        }

        Duration totalDuration = Duration.ZERO;
        LocalDateTime earliestStart = null;

        for (SubTask subTask : subTasks) {
            if (subTask.getDuration() != null) {
                totalDuration = totalDuration.plus(subTask.getDuration());
            }
            // isBeFore - проверяет, находится ли одна дата раньше другой
            if (subTask.getStartTime() != null) {
                if (earliestStart == null || subTask.getStartTime().isBefore(earliestStart)) {
                    earliestStart = subTask.getStartTime();
                }
            }
        }

        epic.setDuration(totalDuration);
        epic.setStartTime(earliestStart);
    }

    @Override
    public void updateTask(Task task) {
        if (tasks.containsKey(task.getId())) {
            Task oldTask = tasks.get(task.getId());
            freeSlots(oldTask);
            if (hasTimeOverlap(task)) {
                markSlotsAsBusy(oldTask);
                return;
            }
            prioritizedTasks.remove(oldTask);
            tasks.put(task.getId(), task);
            prioritizedTasks.add(task);
            markSlotsAsBusy(task);
        }
    }

    @Override
    public void updateEpic(Epic epic) {
        if (epic != null && epics.containsKey(epic.getId())) {
            Epic savedEpic = epics.get(epic.getId());
            savedEpic.setName(epic.getName());
            savedEpic.setDescription(epic.getDescription());
        }
    }

    @Override
    public void updateSubTask(SubTask subTask) {
        if (subTasks.containsKey(subTask.getId())) {
            SubTask savedSubTask = subTasks.get(subTask.getId());
            freeSlots(savedSubTask);
            if (hasTimeOverlap(subTask)) {
                markSlotsAsBusy(savedSubTask);
                return;
            }
            prioritizedTasks.remove(savedSubTask);

            // Если у подзадачи поменялся эпик — перепривязываем
            if (savedSubTask.getEpicId() != subTask.getEpicId()) {
                Epic oldEpic = epics.get(savedSubTask.getEpicId());
                if (oldEpic != null) {
                    oldEpic.removeSubtaskId(subTask.getId());
                    updateEpicStatus(oldEpic);
                    updateEpicTime(oldEpic);
                }

                Epic newEpic = epics.get(subTask.getEpicId());
                if (newEpic != null) {
                    newEpic.addSubtaskId(subTask.getId());
                    updateEpicStatus(newEpic);
                    updateEpicTime(newEpic);
                }
            }

            subTasks.put(subTask.getId(), subTask);
            prioritizedTasks.add(subTask);
            markSlotsAsBusy(subTask);

            Epic epic = epics.get(subTask.getEpicId());
            if (epic != null) {
                updateEpicStatus(epic);
                updateEpicTime(epic);
            }
        }
    }

    @Override
    public void deleteAllTasks() {
        for (Task task : tasks.values()) {
            historyManager.remove(task.getId());
            prioritizedTasks.remove(task);
        }

        tasks.clear();
    }

    @Override
    public void deleteAllEpics() {
        for (Epic epic : epics.values()) {
            historyManager.remove(epic.getId());
        }

        for (SubTask subTask : subTasks.values()) {
            historyManager.remove(subTask.getId());
        }
        epics.clear();
        subTasks.clear();
    }

    @Override
    public void deleteAllSubTasks() {
        for (SubTask subTask : subTasks.values()) {
            historyManager.remove(subTask.getId());
            prioritizedTasks.remove(subTask);
        }
        for (Epic epic : epics.values()) {
            epic.clearSubtaskIds();
            updateEpicStatus(epic);
            updateEpicTime(epic);
        }
        subTasks.clear();
    }

    @Override
    public void deleteTaskById(int id) {
        Task task = tasks.remove(id);
        if (task != null) {
            freeSlots(task);
            prioritizedTasks.remove(task);
        }
        historyManager.remove(id);
    }

    @Override
    public void deleteEpicById(int id) {
        Epic epic = epics.remove(id);
        if (epic != null) {
            for (Integer subId : epic.getSubtaskIds()) {
                subTasks.remove(subId);
                historyManager.remove(subId);
            }
            historyManager.remove(id);
        }
    }

    @Override
    public void deleteSubTaskById(int id) {
        SubTask subTask = subTasks.remove(id);

        if (subTask != null) {
            freeSlots(subTask);
            prioritizedTasks.remove(subTask);

            Epic epic = epics.get(subTask.getEpicId());

            if (epic != null) {
                epic.removeSubtaskId(id);
                updateEpicStatus(epic);
                updateEpicTime(epic);
            }

            historyManager.remove(id);
        }

    }

    @Override
    public List<SubTask> getSubTaskOfEpic(int epicId) {
        Epic epic = epics.get(epicId);
        if (epic == null) {
            return new ArrayList<>();
        }

        List<SubTask> result = new ArrayList<>();
        for (Integer id : epic.getSubtaskIds()) {
            SubTask sub = subTasks.get(id);
            if (sub != null) {
                result.add(sub);
            }
        }
        return result;
    }

    @Override
    public List<Task> getHistory() {
        return historyManager.getHistory();
    }

    @Override
    public List<Task> getPrioritizedTasks() {
        return new ArrayList<>(prioritizedTasks);
    }

    // Отметка слотов занятыми
    protected void markSlotsAsBusy(Task task) {
        if (task.getStartTime() == null || task.getDuration() == null) {
            return;
        }

        LocalDateTime start = task.getStartTime();
        LocalDateTime end = task.getEndTime();

        while (start.isBefore(end)) {
            busySlots.add(start);
            start = start.plusMinutes(15);
        }
    }

    // Освобождение занятых слотов
    protected void freeSlots(Task task) {
        if (task.getStartTime() == null || task.getDuration() == null) {
            return;
        }

        LocalDateTime start = task.getStartTime();
        LocalDateTime end = task.getEndTime();

        while (start.isBefore(end)) {
            busySlots.remove(start);
            start = start.plusMinutes(15);
        }
    }

    // Пересечение по времени
    private boolean hasTimeOverlap(Task newTask) {
        if (newTask.getStartTime() == null || newTask.getDuration() == null) {
            return false;
        }

        LocalDateTime start = newTask.getStartTime();
        LocalDateTime end = newTask.getEndTime();

        while (start.isBefore(end)) {
            if (busySlots.contains(start)) {
                return true;
            }
            start = start.plusMinutes(15);
        }
        return false;
    }

    // Функциональные интерфейсы - содержит ровно 1 абстрактный метод, позволяет писать короткие лямбда выражения и передавать логику в нужный метод

    // Predicate проверяет условие и возвращает true или false
    public List<Task> filterTasks(Predicate<Task> predicate) {
        return tasks.values().stream() // берем задачи и открываем поток
                .filter(predicate)
                .collect(Collectors.toList()); // собирает из потока обратно в List
    }

    // Преобразование задачи в тип R (function - принимает одно значение и возвращает другое)
    public <R> List<R> mapTasks(Function<Task, R> mapper) {
        return tasks.values().stream()
                .map(mapper)  // превращаем в тип R
                .collect(Collectors.toList());
    }

    // Делает действие по условию (Consumer делает действие, только если predicate вернул true)
    public void processTasks(Predicate<Task> predicate, Consumer<Task> action) {
        tasks.values().stream()
                .filter(predicate)
                .forEach(action);
    }

    // Методы с использованием Streams
    public List<Task> getTasksByStatus(TaskStatus status) {
        return tasks.values().stream()
                .filter(task -> task.getStatus() == status)
                .collect(Collectors.toList());
    }

    public List<Epic> getEpicsWithSubtasksGreaterOrEqualToNumber(int minSubtasks) {
        return epics.values().stream()
                .filter(epic -> epic.getSubtaskIds().size() >= minSubtasks)
                .collect(Collectors.toList());
    }

    public long getTotalDurationInMinutes() {
        return Stream.concat(tasks.values().stream(), subTasks.values().stream()) // concat - склеивает потоки в один
                .map(Task::getDuration)
                .filter(Objects::nonNull) // Выбрасываем задачи с null
                .mapToLong(Duration::toMinutes)
                .sum();
    }

    public Map<TaskStatus, List<Task>> groupTasksByStatus() {
        return tasks.values().stream()
                .collect(Collectors.groupingBy(Task::getStatus));
    }

    // Optional - коробка в которой либо задачи, либо null
    public Optional<Task> getLongestTask() {
        return Stream.concat(tasks.values().stream(), subTasks.values().stream())
                .filter(task -> task.getDuration() != null)
                .max(Comparator.comparing(Task::getDuration));
    }

    public String getAllTaskNames() {
        return tasks.values().stream()
                .map(Task::getName)
                .collect(Collectors.joining(", "));
    }

    public boolean areAllEpicSubtasksDone(int epicId) {
        List<SubTask> epicSubTasks = getSubTaskOfEpic(epicId);

        if (epicSubTasks.isEmpty()) {
            return false;
        }

        return epicSubTasks.stream()
                .allMatch(subTask -> subTask.getStatus() == TaskStatus.DONE);
    }

    // Находит startTime == null
    public List<Task> getTasksAndSubtasksWithoutStartTime() {
        return Stream.concat(tasks.values().stream(), subTasks.values().stream())
                .filter(task -> task.getStartTime() == null)
                .collect(Collectors.toList());
    }

    // Вычисляет average sub status == DONE (у конкретного epic)
    public double getAverageDoneSubtasksDurationInMinutes() {
        return subTasks.values().stream()
                .filter(subTask -> subTask.getStatus() == TaskStatus.DONE && subTask.getDuration() != null)
                .mapToLong(subTask -> subTask.getDuration().toMinutes())
                .average()
                .orElse(0.0); // после filter если ни одна задача не DONE то 0
    }

    // Разделяет задачи с startTime и без
    public Map<Boolean, List<Task>> partitionTasksByStartTime() {
        return tasks.values().stream()
                .collect(Collectors.partitioningBy(task -> task.getStartTime() != null));
    }

    // Все epic c subTask c конкретным статусом
    public List<SubTask> getAllEpicsSubtasksByStatus(TaskStatus status) {
        return epics.values().stream()
                // flatMap - скрещивает потоки в один поток у конкретного потока по аналогии с concat
                .flatMap(epic -> getSubTaskOfEpic(epic.getId()).stream())
                .filter(subTask -> subTask.getStatus() == status)
                .collect(Collectors.toList());
    }

    // Плоский список всех задач и подзадач без эпиков
    public List<Task> getAllTasksAndSubtasks() {
        return Stream.concat(tasks.values().stream(), subTasks.values().stream())
                .collect(Collectors.toList());
    }
}
