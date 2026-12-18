package tests;

import interfaces.TaskManager;
import managers.InMemoryTaskManager;

class InMemoryTaskManagerTest extends TaskManagerTest {

    @Override
    protected TaskManager createManager() {
        return new InMemoryTaskManager();
    }
}
