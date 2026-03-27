package com.dayflow.backend.controller

import com.dayflow.backend.model.Task
import com.dayflow.backend.service.GeminiService
import com.dayflow.backend.service.TaskService
import com.dayflow.backend.service.UserService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

data class ChatRequest(
    val userId: Long,
    val message: String
)

data class ChatResponse(
    val reply: String,
    val createdTasks: List<TaskResponse> = emptyList(),
    val completedTasks: List<String> = emptyList(),
    val deletedTasks: List<String> = emptyList()
)

@RestController
@RequestMapping("/api/ai")
class AiController(
    private val geminiService: GeminiService,
    private val taskService: TaskService,
    private val userService: UserService
) {

    @PostMapping("/generate-plan/{userId}")
    fun generatePlan(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val user = userService.getUser(userId)
            val generated = geminiService.generateDayPlan(user.interests, user.energyLevel)

            val today = LocalDate.now()
            val tasks = generated.map { gen ->
                Task(
                    user = user,
                    title = gen.title,
                    description = gen.description,
                    timeSlot = gen.timeSlot,
                    tag = gen.tag,
                    taskDate = today
                )
            }

            val saved = taskService.saveTasks(tasks)
            ResponseEntity.ok(saved.map { it.toResponse() })
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/chat")
    fun chat(@RequestBody request: ChatRequest): ResponseEntity<Any> {
        return try {
            val user = userService.getUser(request.userId)
            val allTasks = taskService.getTasksForDate(request.userId, LocalDate.now())
            val context = if (allTasks.isEmpty()) {
                "У пользователя пока нет задач на сегодня."
            } else {
                allTasks.joinToString("\n") {
                    "- [ID:${it.id}] ${it.title} (${it.timeSlot}, ${it.tag}, ${if (it.isDone) "✅ выполнено" else "⬜ не выполнено"})"
                }
            }

            val aiResponse = geminiService.chatWithActions(request.message, context)

            val createdTasks = mutableListOf<TaskResponse>()
            val completedTasks = mutableListOf<String>()
            val deletedTasks = mutableListOf<String>()

            aiResponse.actions.forEach { action ->
                when (action.type) {
                    "clear_all" -> {
                        allTasks.forEach { task ->
                            taskService.deleteTask(task.id)
                            deletedTasks.add(task.title)
                        }
                    }
                    "create_task" -> {
                        if (action.title.isNotBlank()) {
                            val task = taskService.createTask(
                                userId = request.userId,
                                title = action.title,
                                description = action.description,
                                timeSlot = action.timeSlot.ifEmpty { "09:00 – 10:00" },
                                tag = action.tag.ifEmpty { "Продуктивность" },
                                date = LocalDate.now()
                            )
                            createdTasks.add(task.toResponse())
                        }
                    }
                    "complete_task" -> {
                        val task = allTasks.find {
                            it.title.contains(action.title, ignoreCase = true) && !it.isDone
                        }
                        if (task != null) {
                            taskService.toggleTask(task.id)
                            completedTasks.add(task.title)
                        }
                    }
                    "delete_task" -> {
                        val task = allTasks.find {
                            it.title.contains(action.title, ignoreCase = true)
                        }
                        if (task != null) {
                            taskService.deleteTask(task.id)
                            deletedTasks.add(task.title)
                        }
                    }
                }
            }

            ResponseEntity.ok(ChatResponse(
                reply = aiResponse.reply,
                createdTasks = createdTasks,
                completedTasks = completedTasks,
                deletedTasks = deletedTasks
            ))
        } catch (e: Exception) {
            val errorMessage = when {
                e.message?.contains("429") == true -> "AI сейчас перегружен. Попробуй через минуту."
                e.message?.contains("timeout") == true -> "AI долго думает. Попробуй ещё раз."
                else -> "Произошла ошибка. Попробуй позже."
            }
            ResponseEntity.ok(ChatResponse(reply = errorMessage))
        }
    }
}