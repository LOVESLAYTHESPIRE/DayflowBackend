package com.dayflow.backend.repository

import com.dayflow.backend.model.GoalStep
import org.springframework.data.jpa.repository.JpaRepository

interface GoalStepRepository : JpaRepository<GoalStep, Long> {
    fun findByGoalId(goalId: Long): List<GoalStep>
}