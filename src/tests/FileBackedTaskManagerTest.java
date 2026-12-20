package tests;

import interfaces.TaskManager;
import managers.FileBackedTaskManager;

import java.io.File;
import java.io.IOException;

class FileBackedTaskManagerTest extends TaskManagerTest {

    @Override
    protected TaskManager createManager() throws IOException {
        File file = File.createTempFile("tasks", ".csv");
        return new FileBackedTaskManager(file);

    }

}
