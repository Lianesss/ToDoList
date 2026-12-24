package models;

import java.util.ArrayList;
import java.util.List;

public class Epic extends Task {

    private final List<Integer> subtaskIds = new ArrayList<>();

    // Для HTTP API пустой конструктор чтобы нормально создавался новый объект
    public Epic() {
        super();
    }

    public Epic(String name, String description) {
        super(name, description);
    }

    public Epic(String name, String description, int id, TaskStatus status) {
        super(name, description, id, status);
    }

    public List<Integer> getSubtaskIds() {
        return subtaskIds;
    }

    public void addSubtaskId(int subtasksId) {
        subtaskIds.add(subtasksId);
    }

    //Integer - чтобы удалять именно объект, а не по индексу id
    public void removeSubtaskId(int subtaskId) {
        subtaskIds.remove((Integer) subtaskId);
    }

    public void clearSubtaskIds() {
        subtaskIds.clear();
    }

    @Override
    public String toString() {
        return "Epic{" +
                "id=" + getId() +
                ", name='" + getName() + '\'' +
                ", description='" + getDescription() + '\'' +
                ", status=" + getStatus() +
                ", subtaskIds=" + subtaskIds +
                '}';
    }
}