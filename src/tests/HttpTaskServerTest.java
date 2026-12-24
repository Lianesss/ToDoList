package tests;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import interfaces.TaskManager;
import managers.InMemoryTaskManager;
import models.Epic;
import models.SubTask;
import models.Task;
import models.TaskStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import server.HttpTaskServer;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpTaskServerTest {
    private static final String BASE_URL = "http://localhost:8080";
    private TaskManager manager;
    private HttpTaskServer server;
    private HttpClient client;
    private Gson gson;

    @BeforeEach
    void setUp() throws IOException {
        manager = new InMemoryTaskManager();
        server = new HttpTaskServer(manager);
        server.start();
        client = HttpClient.newHttpClient();
        gson = HttpTaskServer.getGson();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    // Обычные задачи

    @Test
    void shouldCreateTask() throws IOException, InterruptedException {
        Task newTask = new Task("Тест задача", "Описание");
        newTask.setStartTime(LocalDateTime.of(2026, 12, 24, 10, 0));
        newTask.setDuration(Duration.ofMinutes(30));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/task/"))
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(newTask)))
                .build();
        // Отправляем зарос и ждем ответ
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, response.statusCode());
        Task created = gson.fromJson(response.body(), Task.class);
        assertTrue(created.getId() > 0);
        assertEquals("Тест задача", created.getName());
    }

    @Test
    void shouldGetAllTasks() throws IOException, InterruptedException {
        manager.createTask(new Task("Задача 1", "Описание 1"));
        manager.createTask(new Task("Задача 2", "Описание 2"));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/task/"))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        Type listType = new TypeToken<List<Task>>() {
        }.getType(); // Подсказка для Gson, чтобы прочитать из JSON именно List<Task> (Без нее упадет с ошибкой)
        List<Task> tasks = gson.fromJson(response.body(), listType);
        assertEquals(2, tasks.size());
    }

    @Test
    void shouldGetTaskById() throws IOException, InterruptedException {
        Task task = manager.createTask(new Task("Задача", "Описание"));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/task/?id=" + task.getId()))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        Task fetched = gson.fromJson(response.body(), Task.class);
        assertEquals(task.getId(), fetched.getId());
        assertEquals("Задача", fetched.getName());
    }

    @Test
    void shouldUpdateTask() throws IOException, InterruptedException {
        Task task = manager.createTask(new Task("Старая задача", "Описание"));
        task.setName("Обновлённая задача");
        task.setStatus(TaskStatus.DONE);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/task/"))
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(task)))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("Обновлённая задача", manager.getTaskById(task.getId()).getName());
        assertEquals(TaskStatus.DONE, manager.getTaskById(task.getId()).getStatus());
    }

    @Test
    void shouldDeleteTaskById() throws IOException, InterruptedException {
        Task task = manager.createTask(new Task("Задача", "Описание"));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/task/?id=" + task.getId()))
                .DELETE()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(manager.getAllTasks().isEmpty());
    }

    @Test
    void shouldDeleteAllTasks() throws IOException, InterruptedException {
        manager.createTask(new Task("T1", "D1"));
        manager.createTask(new Task("T2", "D2"));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/task/"))
                .DELETE()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(manager.getAllTasks().isEmpty());
    }

    // Эпики

    @Test
    void shouldCreateEpic() throws IOException, InterruptedException {
        Epic epic = new Epic("Эпик 1", "Описание эпика");

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/epic/"))
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(epic)))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, response.statusCode());
        Epic created = gson.fromJson(response.body(), Epic.class);
        assertTrue(created.getId() > 0);
        assertEquals("Эпик 1", created.getName());
    }

    @Test
    void shouldGetEpicById() throws IOException, InterruptedException {
        Epic epic = manager.createEpic(new Epic("Эпик 1", "Описание"));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/epic/?id=" + epic.getId()))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        Epic fetched = gson.fromJson(response.body(), Epic.class);
        assertEquals(epic.getId(), fetched.getId());
    }

    @Test
    void shouldDeleteEpicById() throws IOException, InterruptedException {
        Epic epic = manager.createEpic(new Epic("Эпик 1", "Описание"));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/epic/?id=" + epic.getId()))
                .DELETE()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(manager.getAllEpics().isEmpty());
    }

    // Подзадачи

    @Test
    void shouldCreateSubTask() throws IOException, InterruptedException {
        Epic epic = manager.createEpic(new Epic("Эпик 1", "Описание"));
        SubTask subTask = new SubTask("Подзадача 1", "Описание", epic.getId());
        subTask.setStartTime(LocalDateTime.of(2026, 12, 24, 14, 0));
        subTask.setDuration(Duration.ofMinutes(45));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/subtask/"))
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(subTask)))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, response.statusCode());
        SubTask created = gson.fromJson(response.body(), SubTask.class);
        assertEquals(epic.getId(), created.getEpicId());
    }

    @Test
    void shouldGetSubTaskById() throws IOException, InterruptedException {
        Epic epic = manager.createEpic(new Epic("Эпик 1", "Описание"));
        SubTask subTask = manager.createSubTask(new SubTask("Подзадача 1", "Описание", epic.getId()));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/subtask/?id=" + subTask.getId()))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        SubTask fetched = gson.fromJson(response.body(), SubTask.class);
        assertEquals(subTask.getId(), fetched.getId());
    }

    @Test
    void shouldGetSubTasksOfEpic() throws IOException, InterruptedException {
        Epic epic = manager.createEpic(new Epic("Эпик 1", "Описание"));
        SubTask subTask = manager.createSubTask(new SubTask("Подзадача 1", "Описание", epic.getId()));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/subtask/epic/?id=" + epic.getId()))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        Type subListType = new TypeToken<List<SubTask>>() {
        }.getType();
        List<SubTask> subs = gson.fromJson(response.body(), subListType);
        assertEquals(1, subs.size());
        assertEquals(subTask.getId(), subs.get(0).getId());
    }

    @Test
    void shouldDeleteSubTaskById() throws IOException, InterruptedException {
        Epic epic = manager.createEpic(new Epic("Эпик 1", "Описание"));
        SubTask subTask = manager.createSubTask(new SubTask("Подзадача 1", "Описание", epic.getId()));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/subtask/?id=" + subTask.getId()))
                .DELETE()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(manager.getAllSubTasks().isEmpty());
    }

    // История, приоритетный список и 404

    @Test
    void shouldReturnHistory() throws IOException, InterruptedException {
        Task task = manager.createTask(new Task("Задача", "Описание"));

        // Запрашиваем задачу по HTTP, чтобы она попала в историю
        client.send(HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/task/?id=" + task.getId()))
                .GET().build(), HttpResponse.BodyHandlers.ofString());

        HttpResponse<String> response = client.send(HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/history"))
                .GET().build(), HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        Type listType = new TypeToken<List<Task>>() {
        }.getType();
        List<Task> history = gson.fromJson(response.body(), listType);
        assertEquals(1, history.size());
        assertEquals(task.getId(), history.get(0).getId());
    }

    @Test
    void shouldReturnPrioritizedTasks() throws IOException, InterruptedException {
        Task late = new Task("Поздняя", "D1");
        late.setStartTime(LocalDateTime.of(2026, 12, 24, 16, 0));
        late.setDuration(Duration.ofMinutes(30));
        manager.createTask(late);

        Task early = new Task("Ранняя", "D2");
        early.setStartTime(LocalDateTime.of(2026, 12, 24, 9, 0));
        early.setDuration(Duration.ofMinutes(30));
        manager.createTask(early);

        HttpResponse<String> response = client.send(HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/"))
                .GET().build(), HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        Type listType = new TypeToken<List<Task>>() {
        }.getType();
        List<Task> prioritized = gson.fromJson(response.body(), listType);
        assertEquals(2, prioritized.size());
        assertEquals("Ранняя", prioritized.get(0).getName());
        assertEquals("Поздняя", prioritized.get(1).getName());
    }

    @Test
    void shouldReturn404WhenTaskNotFound() throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/tasks/task/?id=999"))
                .GET().build(), HttpResponse.BodyHandlers.ofString());

        assertEquals(404, response.statusCode());
    }
}