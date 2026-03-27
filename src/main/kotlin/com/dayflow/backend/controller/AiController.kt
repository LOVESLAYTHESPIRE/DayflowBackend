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
    val reply: String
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
            val tasks = taskService.getAllTasks(request.userId)
            val context = tasks.joinToString("\n") {
                "- ${it.title} (${it.timeSlot}, ${it.tag}, ${if (it.isDone) "выполнено" else "не выполнено"})"
            }

            val reply = geminiService.chat(request.message, context)
            ResponseEntity.ok(ChatResponse(reply))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(mapOf("error" to e.message))
        }
    }
}