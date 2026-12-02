package com.educonnect.v8.ai

import com.educonnect.v8.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Production-safe client boundary: Gemini credentials stay on the trusted backend.
 * The proxy accepts {question, persona, curriculum} and returns {answer}.
 */
object TeacherMbithiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    fun offlineAnswer(question: String): String {
        val q = question.lowercase()
        return when {
            q.isBlank() -> "Please type a learning question."
            "math" in q || "mathematics" in q || "calculate" in q ->
                "Let's solve it step by step. Identify what the question is asking, write down the information you know, choose the correct operation, then check your answer."
            "science" in q ->
                "Science helps us understand the natural world. Tell me the topic or exact question and I can guide you through a simple explanation."
            "kiswahili" in q ->
                "Tujifunze hatua kwa hatua. Tafadhali tuma swali kamili au mada ya Kiswahili unayotaka kuelewa."
            "cbc" in q || "competency" in q ->
                "CBC focuses on building competencies through practice, application, collaboration, and reflection. Share your grade and topic for a focused explanation."
            "8-4-4" in q || "844" in q ->
                "I can help with 8-4-4 topics. Tell me the subject, class/form, and topic you are studying."
            else -> "I'm Teacher Mbithi, your offline study assistant. Share your grade, subject, and question so we can work through it together."
        }
    }

    suspend fun askGemini(question: String): String = withContext(Dispatchers.IO) {
        val endpoint = BuildConfig.GEMINI_PROXY_URL.trim()
        if (endpoint.isBlank() || !endpoint.startsWith("https://", ignoreCase = true)) {
            return@withContext offlineAnswer(question)
        }
        try {
            val payload = JSONObject()
                .put("question", question)
                .put("persona", "Teacher Mbithi")
                .put("curriculum", "Kenya CBC and 8-4-4")
                .put("instruction", "Give age-appropriate, step-by-step educational guidance. Do not claim to be a human teacher.")
                .toString()
            val request = Request.Builder()
                .url(endpoint)
                .post(payload.toRequestBody(jsonType))
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext offlineAnswer(question)
                val body = response.body?.string().orEmpty()
                val answer = JSONObject(body).optString("answer").trim()
                if (answer.isBlank()) offlineAnswer(question) else answer
            }
        } catch (_: Exception) {
            offlineAnswer(question)
        }
    }
}
