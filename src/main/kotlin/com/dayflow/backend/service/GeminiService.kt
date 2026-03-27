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

    private val objectMapper = ObjectMapper().apply {
        configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
    }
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

        return parseTasksResponse(callGemini(prompt))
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

        return parseStepsResponse(callGemini(prompt))
    }

    fun chatWithActions(message: String, context: String): ChatAiResponse {
        val prompt = """
            Ты — дружелюбный AI-помощник в таск-менеджере Dayflow. Отвечай на русском, коротко и по делу.
            Ты помогаешь планировать любые задачи: учёба, спорт, работа, хобби — всё что угодно.
            
            Текущие задачи пользователя на сегодня:
            $context
            
            Сообщение пользователя: $message
            
            ВАЖНЫЕ ПРАВИЛА:
            1. Если пользователь просит СОЗДАТЬ план или ДОБАВИТЬ задачи — используй action "create_task"
            2. Если пользователь просит ОПТИМИЗИРОВАТЬ или ПЕРЕДЕЛАТЬ план — сначала используй "clear_all" чтобы удалить все текущие задачи, затем создай новые через "create_task"
            3. Если просит отметить задачу выполненной — используй "complete_task"
            4. Если просит удалить конкретную задачу — используй "delete_task"
            5. Если просто разговор без действий — actions пустой массив
            6. НЕ отказывайся помогать с планированием спорта, тренировок, питания — это нормальные задачи
            7. Будь дружелюбным и помогай даже если запрос неточный
            
            Ответь СТРОГО в формате JSON, без markdown, без пояснений:
            {
              "reply": "Твой текстовый ответ пользователю",
              "actions": [
                {
                  "type": "тип_действия",
                  "title": "Название задачи",
                  "description": "Описание",
                  "timeSlot": "HH:MM – HH:MM",
                  "tag": "Категория"
                }
              ]
            }
            
            Типы действий:
            - "create_task" — создать задачу (title, timeSlot, tag обязательны)
            - "complete_task" — отметить выполненной (title — название существующей задачи)
            - "delete_task" — удалить задачу (title — название существующей задачи)
            - "clear_all" — удалить ВСЕ задачи (title, timeSlot, tag не нужны)
            
            Доступные теги: Продуктивность, Учёба, Здоровье, Творчество, Чтение, Медитация, Проекты, Питание
        """.trimIndent()

        val response = callGemini(prompt)
        return parseChatResponse(response)
    }

    private fun callGemini(prompt: String): String {
        val requestBody = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt)
                    )
                )
            )
        )

        return webClient.post()
            .uri("/v1beta/models/gemini-2.5-flash-lite:generateContent?key=$apiKey")
            .header("Content-Type", "application/json")
            .bodyValue(requestBody)
            .retrieve()
            .bodyToMono(String::class.java)
            .block() ?: throw RuntimeException("Пустой ответ от Gemini")
    }

    private fun parseTasksResponse(response: String): List<GeneratedTask> {
        val text = extractTextFromResponse(response)
        val cleanJson = text.replace("```json", "").replace("```", "").trim()
        return objectMapper.readValue(cleanJson)
    }

    private fun parseStepsResponse(response: String): List<GeneratedStep> {
        val text = extractTextFromResponse(response)
        val cleanJson = text.replace("```json", "").replace("```", "").trim()
        return objectMapper.readValue(cleanJson)
    }

    private fun parseChatResponse(response: String): ChatAiResponse {
        val text = extractTextFromResponse(response)
        val cleanJson = text.replace("```json", "").replace("```", "").trim()
        return try {
            objectMapper.readValue(cleanJson)
        } catch (e: Exception) {
            ChatAiResponse(reply = text, actions = emptyList())
        }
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

data class ChatAction(
    val type: String = "",
    val title: String = "",
    val description: String = "",
    val timeSlot: String = "",
    val tag: String = ""
)

data class ChatAiResponse(
    val reply: String = "",
    val actions: List<ChatAction> = emptyList()
)