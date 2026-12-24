package server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import interfaces.TaskManager;
import managers.Managers;
import models.Epic;
import models.SubTask;
import models.Task;
import models.TaskStatus;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

public class HttpTaskServer {
    private static final int PORT = 8080;
    private final HttpServer httpServer;
    private final TaskManager taskManager;
    private final Gson gson;

    public HttpTaskServer() throws IOException {
        this(Managers.getDefault());
    }

    public HttpTaskServer(TaskManager taskManager) throws IOException {
        this.taskManager = taskManager;
        this.gson = getGson();
        this.httpServer = HttpServer.create(new InetSocketAddress(PORT), 0);
        this.httpServer.createContext("/tasks", this::handle);
    }

    // Обычный new Gson() падает на полях Duration и LocalDateTime
    // Адаптеры - это инструкция для Gson, как переводить эти поля в JSON и обратно
    public static Gson getGson() {
        return new GsonBuilder()
                .registerTypeAdapter(Duration.class, new DurationAdapter())
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .create();
    }

    public void start() {
        httpServer.start();
        System.out.println("HTTP-сервер запущен на порту " + PORT);
    }

    public void stop() {
        httpServer.stop(0);
    }

    // Обработчик путей - маппинг
    private void handle(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            // Эндпоинты
            switch (path) {
                case "/tasks/task":
                case "/tasks/task/":
                    handleTask(exchange, method);
                    break;

                case "/tasks/subtask":
                case "/tasks/subtask/":
                    handleSubTask(exchange, method);
                    break;

                case "/tasks/subtask/epic":
                case "/tasks/subtask/epic/":
                    handleEpicSubTasks(exchange, method);
                    break;

                case "/tasks/epic":
                case "/tasks/epic/":
                    handleEpic(exchange, method);
                    break;

                case "/tasks/history":
                case "/tasks/history/":
                    handleHistory(exchange, method);
                    break;

                case "/tasks":
                case "/tasks/":
                    handlePrioritizedTasks(exchange, method);
                    break;

                default:
                    ResponseSender.send(exchange, 404, "Эндпоинт не найден");
            }
        } catch (NumberFormatException e) {
            ResponseSender.send(exchange, 400, "Некорректный параметр id");
        } catch (JsonSyntaxException e) {
            ResponseSender.send(exchange, 400, "Некорректный формат JSON");
        } catch (Exception e) {
            ResponseSender.send(exchange, 500, "Ошибка на сервере: " + e.getMessage());
        }
    }

    // Обработчики задач
    private void handleTask(HttpExchange exchange, String method) throws IOException {
        Integer id = extractId(exchange); // Достает id после знака вопроса

        switch (method) {
            case "GET":
                // Если клиент не передал id
                if (id == null) {
                    List<Task> tasks = taskManager.getAllTasks();
                    ResponseSender.send(exchange, 200, gson.toJson(tasks));
                } else {
                    Task task = taskManager.getTaskById(id);
                    if (task != null) {
                        ResponseSender.send(exchange, 200, gson.toJson(task));
                    } else {
                        ResponseSender.send(exchange, 404, "Задача с id=" + id + " не найдена");
                    }
                }
                break;

            case "POST":
                String body = readBody(exchange);
                Task task = gson.fromJson(body, Task.class);
                if (task == null) {
                    ResponseSender.send(exchange, 400, "Тело запроса пустое");
                    return;
                }
                // если в теле json не статуса
                if (task.getStatus() == null) {
                    task.setStatus(TaskStatus.NEW);
                }
                // Если id <= 0 значит пользователь хочет новую задачу
                if (task.getId() <= 0) {
                    Task created = taskManager.createTask(task);
                    if (created != null) {
                        ResponseSender.send(exchange, 201, gson.toJson(created));
                    } else {
                        ResponseSender.send(exchange, 406, "Не удалось создать задачу");
                    }
                } else {
                    // Проверка существует ли задача уже с таким id
                    boolean exists = taskManager.getAllTasks().stream().anyMatch(t -> t.getId() == task.getId());
                    if (!exists) {
                        ResponseSender.send(exchange, 404, "Задача с id=" + task.getId() + " не найдена");
                        return;
                    }
                    taskManager.updateTask(task);
                    ResponseSender.send(exchange, 200, gson.toJson(task));
                }
                break;

            case "DELETE":
                if (id == null) {
                    taskManager.deleteAllTasks();
                    ResponseSender.send(exchange, 200, "Все задачи удалены");
                } else {
                    taskManager.deleteTaskById(id);
                    ResponseSender.send(exchange, 200, "Задача с id=" + id + " удалена");
                }
                break;

            default:
                ResponseSender.send(exchange, 405, "Метод не поддерживается");
        }
    }

    private void handleSubTask(HttpExchange exchange, String method) throws IOException {
        Integer id = extractId(exchange);

        switch (method) {
            case "GET":
                if (id == null) {
                    List<SubTask> subTasks = taskManager.getAllSubTasks();
                    ResponseSender.send(exchange, 200, gson.toJson(subTasks));
                } else {
                    SubTask subTask = taskManager.getSubTaskById(id);
                    if (subTask != null) {
                        ResponseSender.send(exchange, 200, gson.toJson(subTask));
                    } else {
                        ResponseSender.send(exchange, 404, "Подзадача с id=" + id + " не найдена");
                    }
                }
                break;

            case "POST":
                String body = readBody(exchange);
                SubTask subTask = gson.fromJson(body, SubTask.class);
                if (subTask == null) {
                    ResponseSender.send(exchange, 400, "Тело запроса пустое");
                    return;
                }
                if (subTask.getStatus() == null) {
                    subTask.setStatus(TaskStatus.NEW);
                }
                if (subTask.getId() <= 0) {
                    SubTask created = taskManager.createSubTask(subTask);
                    if (created != null) {
                        ResponseSender.send(exchange, 201, gson.toJson(created));
                    } else {
                        ResponseSender.send(exchange, 406, "Не удалось создать подзадачу (не найден эпик или пересечение по времени)");
                    }
                } else {
                    boolean exists = taskManager.getAllSubTasks().stream().anyMatch(s -> s.getId() == subTask.getId());
                    if (!exists) {
                        ResponseSender.send(exchange, 404, "Подзадача с id=" + subTask.getId() + " не найдена");
                        return;
                    }
                    taskManager.updateSubTask(subTask);
                    ResponseSender.send(exchange, 200, gson.toJson(subTask));
                }
                break;

            case "DELETE":
                if (id == null) {
                    taskManager.deleteAllSubTasks();
                    ResponseSender.send(exchange, 200, "Все подзадачи удалены");
                } else {
                    taskManager.deleteSubTaskById(id);
                    ResponseSender.send(exchange, 200, "Подзадача с id=" + id + " удалена");
                }
                break;

            default:
                ResponseSender.send(exchange, 405, "Метод не поддерживается");
        }
    }

    // Поддерживает только GET так как в менеджере есть только получение списка всех подзадач эпика
    private void handleEpicSubTasks(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equals(method)) {
            ResponseSender.send(exchange, 405, "Метод не поддерживается");
            return;
        }
        Integer id = extractId(exchange);
        if (id == null) {
            ResponseSender.send(exchange, 400, "Не передан параметр id эпика");
            return;
        }
        // Существует ли вообще epic с таким id
        boolean exists = taskManager.getAllEpics().stream().anyMatch(e -> e.getId() == id);
        if (!exists) {
            ResponseSender.send(exchange, 404, "Эпик с id=" + id + " не найден");
            return;
        }
        List<SubTask> subTasks = taskManager.getSubTaskOfEpic(id);
        ResponseSender.send(exchange, 200, gson.toJson(subTasks));
    }

    private void handleEpic(HttpExchange exchange, String method) throws IOException {
        Integer id = extractId(exchange);

        switch (method) {
            case "GET":
                if (id == null) {
                    List<Epic> epics = taskManager.getAllEpics();
                    ResponseSender.send(exchange, 200, gson.toJson(epics));
                } else {
                    Epic epic = taskManager.getEpicById(id);
                    if (epic != null) {
                        ResponseSender.send(exchange, 200, gson.toJson(epic));
                    } else {
                        ResponseSender.send(exchange, 404, "Эпик с id=" + id + " не найден");
                    }
                }
                break;

            case "POST":
                String body = readBody(exchange);
                Epic epic = gson.fromJson(body, Epic.class);
                if (epic == null) {
                    ResponseSender.send(exchange, 400, "Тело запроса пустое");
                    return;
                }
                if (epic.getStatus() == null) {
                    epic.setStatus(TaskStatus.NEW);
                }
                if (epic.getId() <= 0) {
                    Epic created = taskManager.createEpic(epic);
                    ResponseSender.send(exchange, 201, gson.toJson(created));
                } else {
                    boolean exists = taskManager.getAllEpics().stream().anyMatch(e -> e.getId() == epic.getId());
                    if (!exists) {
                        ResponseSender.send(exchange, 404, "Эпик с id=" + epic.getId() + " не найден");
                        return;
                    }
                    taskManager.updateEpic(epic);
                    ResponseSender.send(exchange, 200, gson.toJson(taskManager.getEpicById(epic.getId())));
                }
                break;

            case "DELETE":
                if (id == null) {
                    taskManager.deleteAllEpics();
                    ResponseSender.send(exchange, 200, "Все эпики удалены");
                } else {
                    taskManager.deleteEpicById(id);
                    ResponseSender.send(exchange, 200, "Эпик с id=" + id + " удалён");
                }
                break;

            default:
                ResponseSender.send(exchange, 405, "Метод не поддерживается");
        }
    }

    private void handleHistory(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equals(method)) {
            ResponseSender.send(exchange, 405, "Метод не поддерживается");
            return;
        }
        List<Task> history = taskManager.getHistory();
        ResponseSender.send(exchange, 200, gson.toJson(history));
    }

    private void handlePrioritizedTasks(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equals(method)) {
            ResponseSender.send(exchange, 405, "Метод не поддерживается");
            return;
        }
        List<Task> prioritized = taskManager.getPrioritizedTasks();
        ResponseSender.send(exchange, 200, gson.toJson(prioritized));
    }

    // Помощник, который вытаскивает id после ?
    private Integer extractId(HttpExchange exchange) {
        String query = exchange.getRequestURI().getQuery();
        if (query == null || query.isEmpty()) {
            return null;
        }
        for (String param : query.split("&")) { // http://localhost:8080/tasks/task/?name=test&id=5
            String[] pair = param.split("=", 2);
            if (pair.length == 2 && "id".equals(pair[0])) {
                return Integer.parseInt(pair[1]);
            }
        }

        // Если id не было (/tasks/task/?name=test)
        return null;
    }

    private String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }
}
