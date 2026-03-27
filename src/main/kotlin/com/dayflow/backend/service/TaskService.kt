package com.dayflow.backend.service

import com.dayflow.backend.model.Task
import com.dayflow.backend.model.User
import com.dayflow.backend.repository.TaskRepository
import com.dayflow.backend.repository.UserRepository
import org.springframework.stereotype.Service
import java.time.LocalDate

@Service
class TaskService(
    private val taskRepository: TaskRepository,
    private val userRepository: UserRepository
) {

    fun getTasksForDate(userId: Long, date: LocalDate): List<Task> {
        return taskRepository.findByUserIdAndTaskDate(userId, date)
    }

    fun getAllTasks(userId: Long): List<Task> {
        return taskRepository.findByUserId(userId)
    }

    fun createTask(userId: Long, title: String, description: String, timeSlot: String, tag: String, date: LocalDate): Task {
        val user = userRepository.findById(userId)
            .orElseThrow { RuntimeException("Пользователь не найден") }
        val task = Task(
            user = user,
            title = title,
            description = description,
            timeSlot = timeSlot,
            tag = tag,
            taskDate = date
        )
        return taskRepository.save(task)
    }

    fun toggleTask(taskId: Long): Task {
        val task = taskRepository.findById(taskId)
            .orElseThrow { RuntimeException("Задача не найдена") }
        val updated = task.copy(isDone = !task.isDone)
        return taskRepository.save(updated)
    }

    fun saveTasks(tasks: List<Task>): List<Task> {
        return taskRepository.saveAll(tasks)
    }

    fun deleteTask(taskId: Long) {
        taskRepository.deleteById(taskId)
    }
}