package com.dayflow.backend

import com.dayflow.backend.model.GoalStep
import com.dayflow.backend.repository.GoalRepository
import com.dayflow.backend.repository.GoalStepRepository
import com.dayflow.backend.repository.TaskRepository
import com.dayflow.backend.repository.UserRepository
import com.dayflow.backend.service.GoalService
import com.dayflow.backend.service.TaskService
import com.dayflow.backend.service.UserService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.time.LocalDate

@SpringBootTest(
	properties = [
		"spring.datasource.url=jdbc:h2:mem:dayflow_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false",
		"gemini.api-key=test-key"
	]
)
class BackendApplicationTests @Autowired constructor(
	private val userService: UserService,
	private val taskService: TaskService,
	private val goalService: GoalService,
	private val userRepository: UserRepository,
	private val taskRepository: TaskRepository,
	private val goalRepository: GoalRepository,
	private val goalStepRepository: GoalStepRepository
) {

	@BeforeEach
	fun cleanDatabase() {
		goalStepRepository.deleteAll()
		goalRepository.deleteAll()
		taskRepository.deleteAll()
		userRepository.deleteAll()
	}

	@Test
	fun contextLoads() {
		assertNotNull(userService)
		assertNotNull(taskService)
		assertNotNull(goalService)
	}

	@Test
	fun `user can register login and update profile`() {
		val user = userService.register(
			email = "student@example.com",
			password = "TestPass123",
			name = "Алексей"
		)

		val loggedIn = userService.login("student@example.com", "TestPass123")
		val updated = userService.updateProfile(
			userId = user.id,
			interests = listOf("Программирование", "Учеба"),
			energyLevel = "Средний"
		)

		assertEquals(user.id, loggedIn.id)
		assertNotEquals("TestPass123", user.password)
		assertEquals(listOf("Программирование", "Учеба"), updated.interests)
		assertEquals("Средний", updated.energyLevel)
	}

	@Test
	fun `registration rejects weak password`() {
		assertThrows(RuntimeException::class.java) {
			userService.register("weak@example.com", "123456", "Алексей")
		}
	}

	@Test
	fun `registration fails when email already exists`() {
		userService.register("student@example.com", "TestPass123", "Алексей")

		assertThrows(RuntimeException::class.java) {
			userService.register("student@example.com", "AnotherPass123", "Другой пользователь")
		}
	}

	@Test
	fun `task can be created and marked as done`() {
		val user = userService.register("task-user@example.com", "TestPass123", "Алексей")
		val date = LocalDate.of(2026, 4, 23)

		val task = taskService.createTask(
			userId = user.id,
			title = "Подготовить отчет",
			description = "Оформить результаты тестирования",
			timeSlot = "10:00 - 11:00",
			tag = "Учеба",
			date = date
		)
		val toggled = taskService.toggleTask(task.id)
		val tasksForDate = taskService.getTasksForDate(user.id, date)

		assertEquals("Подготовить отчет", task.title)
		assertFalse(task.isDone)
		assertTrue(toggled.isDone)
		assertEquals(1, tasksForDate.size)
	}

	@Test
	fun `goal can be created and step can be toggled`() {
		val user = userService.register("goal-user@example.com", "TestPass123", "Алексей")
		val goal = goalService.createGoal(user.id, "Защитить диплом", "2026-06-01")
		val updatedGoal = goalService.updateSteps(
			goalId = goal.id,
			steps = listOf(
				GoalStep(stepNumber = 1, title = "Написать третью главу"),
				GoalStep(stepNumber = 2, title = "Провести тестирование")
			)
		)
		val firstStep = goalStepRepository.findByGoalId(updatedGoal.id).first()

		val toggledStep = goalService.toggleStep(firstStep.id)

		assertEquals(2, goalStepRepository.findByGoalId(updatedGoal.id).size)
		assertEquals("Защитить диплом", goalService.getGoalById(updatedGoal.id).title)
		assertTrue(toggledStep.isDone)
	}
}
