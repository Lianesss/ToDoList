package tests;

import interfaces.TaskManager;
import managers.FileBackedTaskManager;

import java.io.File;
import java.io.IOException;

class FileBackedTaskManagerTest extends TaskManagerTest {

    @Override
    protected TaskManager createManager() {
        try {
            File file = File.createTempFile("tasks", ".csv");
            return new FileBackedTaskManager(file);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
