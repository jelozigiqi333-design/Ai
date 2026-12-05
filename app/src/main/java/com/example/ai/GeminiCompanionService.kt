package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.CharacterPersona
import com.example.model.ChatMessage
import com.example.model.GeminiModelOption
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "GeminiCompanionService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIM_PX = 1280

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface StreamEvent {
    data class Delta(val accumulatedText: String, val modelId: String) : StreamEvent
    data class Completed(val fullText: String, val modelId: String) : StreamEvent
}

class GeminiCompanionService {
    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    private fun getOrCreateModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        character: CharacterPersona
    ): GenerativeModel {
        val cacheKey = "$modelName:$thinkingLevel:${character.id}"
        return modelCache.getOrPut(cacheKey) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        this.thinkingLevel = thinkingLevel
                    }
                },
                systemInstruction = content {
                    text(character.systemPrompt)
                }
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryModelId: String,
        fallbackModelId: String,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        if (primaryModelId == fallbackModelId) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, fallbackModelId) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, primaryModelId) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $primaryModelId timed out; falling back to $fallbackModelId", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model $primaryModelId hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, fallbackModelId) }
    }

    fun streamReply(
        history: List<ChatMessage>,
        userPrompt: String,
        imageBitmap: Bitmap?,
        character: CharacterPersona,
        preferredModel: GeminiModelOption
    ): Flow<StreamEvent> = flow {
        val primary = getOrCreateModel(
            modelName = preferredModel.modelId,
            thinkingLevel = preferredModel.thinkingLevel,
            character = character
        )
        val fallback = getOrCreateModel(
            modelName = GeminiModelOption.FLASH_LITE.modelId,
            thinkingLevel = ThinkingLevel.MINIMAL,
            character = character
        )

        val recentHistory: List<Content> = history
            .takeLast(14)
            .filter { it.text.isNotBlank() }
            .map { msg ->
                val role = if (msg.role == "model") "model" else "user"
                content(role = role) { text(msg.text) }
            }

        val scaledBitmap = imageBitmap?.let { scaleDownIfNeeded(it) }
        val userContent = content(role = "user") {
            if (scaledBitmap != null) {
                image(scaledBitmap)
            }
            text(userPrompt)
        }

        val result = runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryModelId = preferredModel.modelId,
            fallbackModelId = GeminiModelOption.FLASH_LITE.modelId
        ) { model, activeModelId ->
            val chat = model.startChat(history = recentHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(StreamEvent.Delta(accumulated.toString(), activeModelId))
                }
            }
            Pair(accumulated.toString(), activeModelId)
        }

        val finalText = result.first.trim()
        if (finalText.isBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
        emit(StreamEvent.Completed(finalText, result.second))
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val maxDim = maxOf(bitmap.width, bitmap.height)
        if (maxDim <= MAX_IMAGE_DIM_PX) return bitmap
        val ratio = MAX_IMAGE_DIM_PX.toFloat() / maxDim.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
