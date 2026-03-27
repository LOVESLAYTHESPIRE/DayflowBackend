package com.dayflow.backend.controller

import com.dayflow.backend.model.Goal
import com.dayflow.backend.model.GoalStep
import com.dayflow.backend.service.GoalService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

data class CreateGoalRequest(
    val userId: Long,
    val title: String,
    val deadline: String? = null
)

data class GoalStepRequest(
    val stepNumber: Int,
    val title: String,
    val deadline: String = "",
    val isDone: Boolean = false
)

data class UpdateStepsRequest(
    val steps: List<GoalStepRequest>
)

data class GoalStepResponse(
    val id: Long,
    val stepNumber: Int,
    val title: String,
    val deadline: String,
    val isDone: Boolean
)

data class GoalResponse(
    val id: Long,
    val title: String,
    val deadline: String?,
    val progress: Float,
    val steps: List<GoalStepResponse>
)

fun Goal.toResponse() = GoalResponse(
    id = id,
    title = title,
    deadline = deadline?.toString(),
    progress = progress,
    steps = steps.map { it.toResponse() }
)

fun GoalStep.toResponse() = GoalStepResponse(
    id = id,
    stepNumber = stepNumber,
    title = title,
    deadline = deadline,
    isDone = isDone
)

@RestController
@RequestMapping("/api/goals")
class GoalController(private val goalService: GoalService) {

    @GetMapping("/{userId}")
    fun getGoals(@PathVariable userId: Long): ResponseEntity<List<GoalResponse>> {
        val goals = goalService.getGoals(userId)
        return ResponseEntity.ok(goals.map { it.toResponse() })
    }

    @PostMapping
    fun createGoal(@RequestBody request: CreateGoalRequest): ResponseEntity<GoalResponse> {
        val goal = goalService.createGoal(request.userId, request.title, request.deadline)
        return ResponseEntity.ok(goal.toResponse())
    }

    @PutMapping("/{goalId}/steps")
    fun updateSteps(
        @PathVariable goalId: Long,
        @RequestBody request: UpdateStepsRequest
    ): ResponseEntity<GoalResponse> {
        val steps = request.steps.map {
            GoalStep(
                stepNumber = it.stepNumber,
                title = it.title,
                deadline = it.deadline,
                isDone = it.isDone
            )
        }
        val goal = goalService.updateSteps(goalId, steps)
        return ResponseEntity.ok(goal.toResponse())
    }

    @PutMapping("/steps/{stepId}/toggle")
    fun toggleStep(@PathVariable stepId: Long): ResponseEntity<GoalStepResponse> {
        val step = goalService.toggleStep(stepId)
        return ResponseEntity.ok(step.toResponse())
    }
}