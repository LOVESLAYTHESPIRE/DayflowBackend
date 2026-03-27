package com.dayflow.backend.model

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "users")
data class User(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(unique = true, nullable = false)
    val email: String = "",

    @Column(nullable = false)
    val password: String = "",

    val name: String = "",

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_interests", joinColumns = [JoinColumn(name = "user_id")])
    @Column(name = "interest")
    val interests: List<String> = emptyList(),

    @Column(name = "energy_level")
    val energyLevel: String = "Средний",

    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now()
)