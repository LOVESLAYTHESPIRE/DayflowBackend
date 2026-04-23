package com.dayflow.backend.service

import com.dayflow.backend.model.Goal
import com.dayflow.backend.model.GoalStep
import com.dayflow.backend.repository.GoalRepository
import com.dayflow.backend.repository.GoalStepRepository
import com.dayflow.backend.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class GoalService(
    private val goalRepository: GoalRepository,
    private val goalStepRepository: GoalStepRepository,
    private val userRepository: UserRepository
) {

    fun getGoals(userId: Long): List<Goal> {
        return goalRepository.findByUserId(userId)
    }

    fun getGoalById(goalId: Long): Goal {
        return goalRepository.findById(goalId)
            .orElseThrow { RuntimeException("Цель не найдена") }
    }

    fun createGoal(userId: Long, title: String, deadline: String?): Goal {
        val user = userRepository.findById(userId)
            .orElseThrow { RuntimeException("Пользователь не найден") }
        val goal = Goal(
            user = user,
            title = title,
            deadline = deadline?.let { java.time.LocalDate.parse(it) }
        )
        return goalRepository.save(goal)
    }

    fun updateSteps(goalId: Long, steps: List<GoalStep>): Goal {
        val goal = goalRepository.findById(goalId)
            .orElseThrow { RuntimeException("Цель не найдена") }

        goalStepRepository.deleteAll(goal.steps)

        val newSteps = steps.map { it.copy(goal = goal) }
        goalStepRepository.saveAll(newSteps)

        val doneCount = newSteps.count { it.isDone }
        val progress = if (newSteps.isNotEmpty()) doneCount.toFloat() / newSteps.size else 0f
        val updated = goal.copy(progress = progress)

        return goalRepository.save(updated)
    }

    fun toggleStep(stepId: Long): GoalStep {
        val step = goalStepRepository.findById(stepId)
            .orElseThrow { RuntimeException("Шаг не найден") }
        val updated = step.copy(isDone = !step.isDone)
        goalStepRepository.save(updated)

        // Пересчитываем прогресс цели
        val goal = step.goal ?: return updated
        val allSteps = goalStepRepository.findByGoalId(goal.id)
        val doneCount = allSteps.count { if (it.id == stepId) !step.isDone else it.isDone }
        val progress = if (allSteps.isNotEmpty()) doneCount.toFloat() / allSteps.size else 0f
        goalRepository.save(goal.copy(progress = progress))

        return updated
    }
}
