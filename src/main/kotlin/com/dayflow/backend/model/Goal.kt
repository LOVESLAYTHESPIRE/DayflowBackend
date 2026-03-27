package com.dayflow.backend.model

import jakarta.persistence.*
import java.time.LocalDate

@Entity
@Table(name = "goals")
data class Goal(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User? = null,

    @Column(nullable = false)
    val title: String = "",

    val deadline: LocalDate? = null,

    val progress: Float = 0f,

    @OneToMany(mappedBy = "goal", cascade = [CascadeType.ALL], orphanRemoval = true)
    val steps: List<GoalStep> = emptyList()
)

@Entity
@Table(name = "goal_steps")
data class GoalStep(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "goal_id", nullable = false)
    val goal: Goal? = null,

    @Column(name = "step_number")
    val stepNumber: Int = 0,

    @Column(nullable = false)
    val title: String = "",

    val deadline: String = "",

    @Column(name = "is_done")
    val isDone: Boolean = false
)