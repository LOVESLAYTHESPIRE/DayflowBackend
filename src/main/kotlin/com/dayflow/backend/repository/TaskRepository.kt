package com.dayflow.backend.repository

import com.dayflow.backend.model.Task
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate

interface TaskRepository : JpaRepository<Task, Long> {
    fun findByUserIdAndTaskDate(userId: Long, taskDate: LocalDate): List<Task>
    fun findByUserId(userId: Long): List<Task>
}