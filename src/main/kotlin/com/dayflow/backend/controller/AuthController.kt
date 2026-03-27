package com.dayflow.backend.controller

import com.dayflow.backend.model.User
import com.dayflow.backend.service.UserService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

data class RegisterRequest(
    val email: String,
    val password: String,
    val name: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class ProfileRequest(
    val interests: List<String>,
    val energyLevel: String
)

data class UserResponse(
    val id: Long,
    val email: String,
    val name: String,
    val interests: List<String>,
    val energyLevel: String
)

fun User.toResponse() = UserResponse(
    id = id,
    email = email,
    name = name,
    interests = interests,
    energyLevel = energyLevel
)

@RestController
@RequestMapping("/api/auth")
class AuthController(private val userService: UserService) {

    @PostMapping("/register")
    fun register(@RequestBody request: RegisterRequest): ResponseEntity<Any> {
        return try {
            val user = userService.register(request.email, request.password, request.name)
            ResponseEntity.ok(user.toResponse())
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<Any> {
        return try {
            val user = userService.login(request.email, request.password)
            ResponseEntity.ok(user.toResponse())
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(mapOf("error" to e.message))
        }
    }

    @PutMapping("/profile/{userId}")
    fun updateProfile(
        @PathVariable userId: Long,
        @RequestBody request: ProfileRequest
    ): ResponseEntity<UserResponse> {
        val user = userService.updateProfile(userId, request.interests, request.energyLevel)
        return ResponseEntity.ok(user.toResponse())
    }

    @GetMapping("/user/{userId}")
    fun getUser(@PathVariable userId: Long): ResponseEntity<UserResponse> {
        val user = userService.getUser(userId)
        return ResponseEntity.ok(user.toResponse())
    }
}