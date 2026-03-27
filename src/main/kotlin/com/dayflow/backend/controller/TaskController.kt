package com.dayflow.backend.controller

import com.dayflow.backend.model.Task
import com.dayflow.backend.service.TaskService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

data class CreateTaskRequest(
    val userId: Long,
    val title: String,
    val description: String = "",
    val timeSlot: String = "",
    val tag: String = "",
    val date: String
)

data class TaskResponse(
    val id: Long,
    val title: String,
    val description: String,
    val timeSlot: String,
    val tag: String,
    val isDone: Boolean,
    val taskDate: String
)

fun Task.toResponse() = TaskResponse(
    id = id,
    title = title,
    description = description,
    timeSlot = timeSlot,
    tag = tag,
    isDone = isDone,
    taskDate = taskDate.toString()
)

@RestController
@RequestMapping("/api/tasks")
class TaskController(private val taskService: TaskService) {

    @GetMapping("/{userId}")
    fun getTasks(
        @PathVariable userId: Long,
        @RequestParam(required = false) date: String?
    ): ResponseEntity<List<TaskResponse>> {
        val tasks = if (date != null) {
            taskService.getTasksForDate(userId, LocalDate.parse(date))
        } else {
            taskService.getAllTasks(userId)
        }
        return ResponseEntity.ok(tasks.map { it.toResponse() })
    }

    @PostMapping
    fun createTask(@RequestBody request: CreateTaskRequest): ResponseEntity<TaskResponse> {
        val task = taskService.createTask(
            userId = request.userId,
            title = request.title,
            description = request.description,
            timeSlot = request.timeSlot,
            tag = request.tag,
            date = LocalDate.parse(request.date)
        )
        return ResponseEntity.ok(task.toResponse())
    }

    @PutMapping("/{taskId}/toggle")
    fun toggleTask(@PathVariable taskId: Long): ResponseEntity<TaskResponse> {
        val task = taskService.toggleTask(taskId)
        return ResponseEntity.ok(task.toResponse())
    }

    @DeleteMapping("/{taskId}")
    fun deleteTask(@PathVariable taskId: Long): ResponseEntity<Void> {
        taskService.deleteTask(taskId)
        return ResponseEntity.ok().build()
    }
}