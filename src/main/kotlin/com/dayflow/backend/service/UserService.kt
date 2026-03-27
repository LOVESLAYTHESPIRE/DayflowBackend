package com.dayflow.backend.service

import com.dayflow.backend.model.User
import com.dayflow.backend.repository.UserRepository
import org.springframework.stereotype.Service

@Service
class UserService(private val userRepository: UserRepository) {

    fun register(email: String, password: String, name: String): User {
        if (userRepository.existsByEmail(email)) {
            throw RuntimeException("Пользователь с таким email уже существует")
        }
        val user = User(
            email = email,
            password = password,
            name = name
        )
        return userRepository.save(user)
    }

    fun login(email: String, password: String): User {
        val user = userRepository.findByEmail(email)
            .orElseThrow { RuntimeException("Пользователь не найден") }
        if (user.password != password) {
            throw RuntimeException("Неверный пароль")
        }
        return user
    }

    fun updateProfile(userId: Long, interests: List<String>, energyLevel: String): User {
        val user = userRepository.findById(userId)
            .orElseThrow { RuntimeException("Пользователь не найден") }
        val updated = user.copy(
            interests = interests,
            energyLevel = energyLevel
        )
        return userRepository.save(updated)
    }

    fun getUser(userId: Long): User {
        return userRepository.findById(userId)
            .orElseThrow { RuntimeException("Пользователь не найден") }
    }
}