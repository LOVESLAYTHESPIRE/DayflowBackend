package com.dayflow.backend.repository

import com.dayflow.backend.model.Goal
import org.springframework.data.jpa.repository.JpaRepository

interface GoalRepository : JpaRepository<Goal, Long> {
    fun findByUserId(userId: Long): List<Goal>
}