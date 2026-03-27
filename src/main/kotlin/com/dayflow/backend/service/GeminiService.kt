package com.dayflow.backend.service

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.reactive.function.client.WebClient
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue

@Service
class GeminiService(
    @Value("\${gemini.api-key}") private val apiKey: String
) {

    private val webClient = WebClient.builder()
        .baseUrl("https://generativelanguage.googleapis.com")
        .build()

    private val objectMapper = ObjectMapper()

    fun generateDayPlan(interests: List<String>, energyLevel: String): List<GeneratedTask> {
        val prompt = """
            Ты — AI-планировщик дня. Составь план дня из 5-7 задач.
            
            Интересы пользователя: ${interests.joinToString(", ")}
            Уровень энергии: $energyLevel
            
            Ответь СТРОГО в формате JSON массива, без markdown, без пояснений:
            [
              {
                "title": "Название задачи",
                "description": "Краткое описание",
                "timeSlot": "HH:MM – HH:MM",
                "tag": "Категория"
              }
            ]
            
            Правила:
            - Задачи должны соответствовать интересам
            - При низкой энергии — лёгкие задачи, при высокой — сложные
            - Теги: одна из категорий интересов
            - Время с 08:00 до 21:00
            - Задачи по 30-90 минут
        """.trimIndent()

        val requestBody = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt)
                    )
                )
            )
        )

        val response = webClient.post()
            .uri("/v1beta/models/gemini-2.5-flash-lite:generateContent?key=$apiKey")
            .header("Content-Type", "application/json")
            .bodyValue(requestBody)
            .retrieve()
            .bodyToMono(String::class.java)
            .block() ?: throw RuntimeException("Пустой ответ от Gemini")

        return parseGeminiResponse(response)
    }

    fun generateGoalSteps(goalTitle: String, deadline: String?): List<GeneratedStep> {
        val deadlineText = if (deadline != null) "Дедлайн: $deadline" else "Без конкретного дедлайна"

        val prompt = """
            Разбей цель на 3-5 конкретных шагов.
            
            Цель: $goalTitle
            $deadlineText
            
            Ответь СТРОГО в формате JSON массива, без markdown, без пояснений:
            [
              {
                "stepNumber": 1,
                "title": "Название шага",
                "deadline": "до ДД.ММ или описание срока"
              }
            ]
        """.trimIndent()

        val requestBody = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt)
                    )
                )
            )
        )

        val response = webClient.post()
            .uri("/v1beta/models/gemini-2.5-flash-lite:generateContent?key=$apiKey")
            .header("Content-Type", "application/json")
            .bodyValue(requestBody)
            .retrieve()
            .bodyToMono(String::class.java)
            .block() ?: throw RuntimeException("Пустой ответ от Gemini")

        return parseGoalStepsResponse(response)
    }

    fun chat(message: String, context: String): String {
        val prompt = """
            Ты — AI-помощник в таск-менеджере Dayflow.
            
            Контекст задач пользователя:
            $context
            
            Сообщение пользователя: $message
            
            Ответь коротко и по делу на русском языке.
        """.trimIndent()

        val requestBody = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt)
                    )
                )
            )
        )

        val response = webClient.post()
            .uri("/v1beta/models/gemini-2.5-flash-lite:generateContent?key=$apiKey")
            .header("Content-Type", "application/json")
            .bodyValue(requestBody)
            .retrieve()
            .bodyToMono(String::class.java)
            .block() ?: throw RuntimeException("Пустой ответ от Gemini")

        return extractTextFromResponse(response)
    }

    private fun parseGeminiResponse(response: String): List<GeneratedTask> {
        val text = extractTextFromResponse(response)
        val cleanJson = text.replace("```json", "").replace("```", "").trim()
        return objectMapper.readValue(cleanJson)
    }

    private fun parseGoalStepsResponse(response: String): List<GeneratedStep> {
        val text = extractTextFromResponse(response)
        val cleanJson = text.replace("```json", "").replace("```", "").trim()
        return objectMapper.readValue(cleanJson)
    }

    private fun extractTextFromResponse(response: String): String {
        val root = objectMapper.readTree(response)
        return root["candidates"]?.get(0)
            ?.get("content")?.get("parts")?.get(0)
            ?.get("text")?.asText()
            ?: throw RuntimeException("Не удалось распарсить ответ Gemini")
    }
}

data class GeneratedTask(
    val title: String = "",
    val description: String = "",
    val timeSlot: String = "",
    val tag: String = ""
)

data class GeneratedStep(
    val stepNumber: Int = 0,
    val title: String = "",
    val deadline: String = ""
)