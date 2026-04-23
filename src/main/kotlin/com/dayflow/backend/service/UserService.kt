package com.dayflow.backend.service

import com.dayflow.backend.model.User
import com.dayflow.backend.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

@Service
class UserService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder
) {

    fun register(email: String, password: String, name: String): User {
        validateEmail(email)
        validatePassword(password)
        if (name.isBlank()) {
            throw RuntimeException("Name must not be empty")
        }
        if (userRepository.existsByEmail(email.trim())) {
            throw RuntimeException("User with this email already exists")
        }
        val user = User(
            email = email.trim(),
            password = passwordEncoder.encode(password),
            name = name.trim()
        )
        return userRepository.save(user)
    }

    fun login(email: String, password: String): User {
        val user = userRepository.findByEmail(email.trim())
            .orElseThrow { RuntimeException("User not found") }
        if (!passwordEncoder.matches(password, user.password)) {
            throw RuntimeException("Invalid password")
        }
        return user
    }

    fun updateProfile(userId: Long, interests: List<String>, energyLevel: String): User {
        val user = userRepository.findById(userId)
            .orElseThrow { RuntimeException("User not found") }
        val updated = user.copy(
            interests = interests,
            energyLevel = energyLevel
        )
        return userRepository.save(updated)
    }

    fun getUser(userId: Long): User {
        return userRepository.findById(userId)
            .orElseThrow { RuntimeException("User not found") }
    }

    private fun validateEmail(email: String) {
        val trimmed = email.trim()
        val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")
        if (trimmed.isBlank() || !emailRegex.matches(trimmed)) {
            throw RuntimeException("Invalid email")
        }
    }

    private fun validatePassword(password: String) {
        if (password.length < 8) {
            throw RuntimeException("Password must contain at least 8 characters")
        }
        if (!password.any { it.isLetter() }) {
            throw RuntimeException("Password must contain at least one letter")
        }
        if (!password.any { it.isDigit() }) {
            throw RuntimeException("Password must contain at least one digit")
        }
    }
}
