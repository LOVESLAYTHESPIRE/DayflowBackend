package com.dayflow.backend.model

import jakarta.persistence.*
import java.time.LocalDate

@Entity
@Table(name = "tasks")
data class Task(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User? = null,

    @Column(nullable = false)
    val title: String = "",

    val description: String = "",

    @Column(name = "time_slot")
    val timeSlot: String = "",

    val tag: String = "",

    @Column(name = "is_done")
    val isDone: Boolean = false,

    @Column(name = "task_date")
    val taskDate: LocalDate = LocalDate.now()
)