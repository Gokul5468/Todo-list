package com.example.todo.controller;

import com.example.todo.model.Task;
import com.example.todo.model.User;
import com.example.todo.repository.TaskRepository;
import com.example.todo.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/tasks")
@CrossOrigin(origins = "*")
public class TaskController {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskController(TaskRepository taskRepository, UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<Task>> getTasks(
            @RequestParam Long userId,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String filterStatus,
            @RequestParam(required = false) String filterPriority
    ) {
        List<Task> tasks = taskRepository.findByUserId(userId);

        // Filtering
        if (filterStatus != null && !filterStatus.isEmpty()) {
            tasks = tasks.stream()
                    .filter(t -> t.getStatus().equalsIgnoreCase(filterStatus))
                    .collect(Collectors.toList());
        }
        if (filterPriority != null && !filterPriority.isEmpty()) {
            tasks = tasks.stream()
                    .filter(t -> t.getPriority().equalsIgnoreCase(filterPriority))
                    .collect(Collectors.toList());
        }

        // Sorting
        if (sortBy != null) {
            switch (sortBy.toLowerCase()) {
                case "priority":
                    // Custom sort logic based on priority logic (Urgent > Normal > Do when time allows)
                    // We can map strings to int for comparision
                    tasks.sort(Comparator.comparingInt(this::getPriorityScore));
                    break;
                case "status":
                    tasks.sort(Comparator.comparing(Task::getStatus));
                    break;
                case "deadline":
                    tasks.sort(Comparator.comparing(Task::getDeadline, Comparator.nullsLast(Comparator.naturalOrder())));
                    break;
            }
        }

        return ResponseEntity.ok(tasks);
    }

    private int getPriorityScore(Task t) {
        String p = t.getPriority().toLowerCase();
        if (p.contains("urgent")) return 1;
        if (p.contains("normal")) return 2;
        return 3;
    }

    @PostMapping
    public ResponseEntity<?> addTask(@RequestBody Task task, @RequestParam Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return ResponseEntity.badRequest().body("User not found");
        }
        task.setUser(user);
        Task savedTask = taskRepository.save(task);
        return ResponseEntity.ok(savedTask);
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<?> removeTask(@PathVariable Long taskId) {
        taskRepository.deleteById(taskId);
        return ResponseEntity.ok().build();
    }
}
