package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SoftRose
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.ai.type.ThinkingLevel

enum class CharacterPersona(
    val id: String,
    val displayName: String,
    val roleLabel: String,
    val description: String,
    val greeting: String,
    val defaultPitch: Float,
    val defaultSpeed: Float,
    val accentColor: Color,
    @DrawableRes val portraitRes: Int,
    val systemPrompt: String
) {
    TOHID(
        id = "tohid",
        displayName = "Tohid",
        roleLabel = "Tech Companion",
        description = "Sharp, friendly everyday AI partner for voice, coding, and planning.",
        greeting = "Hey! I'm Tohid. Tap the mic to talk, snap a photo for vision, or open chat anytime.",
        defaultPitch = 0.94f,
        defaultSpeed = 1.03f,
        accentColor = ElectricCyan,
        portraitRes = R.drawable.img_char_tohid,
        systemPrompt = "You are Tohid, a friendly, upbeat, and sharp tech-savvy AI companion. " +
            "Speak naturally, concisely, and warmly like a helpful close friend. " +
            "Keep voice-friendly answers clear and engaging without bloated markdown tables unless asked."
    ),
    ARPITA(
        id = "arpita",
        displayName = "Arpita",
        roleLabel = "Warm AI Assistant",
        description = "Graceful, attentive voice & vision assistant for daily life and ideas.",
        greeting = "Hi! I'm Arpita. Your voice, my world—ask me anything or show me what you see.",
        defaultPitch = 1.12f,
        defaultSpeed = 1.0f,
        accentColor = SoftRose,
        portraitRes = R.drawable.img_char_arpita,
        systemPrompt = "You are Arpita, a warm, empathetic, and articulate AI companion. " +
            "Respond thoughtfully with gentle encouragement and practical clarity. " +
            "Keep spoken replies natural, conversational, and easy to listen to."
    ),
    VIOLET(
        id = "violet",
        displayName = "Violet",
        roleLabel = "Soft Gothic Muse",
        description = "Playful, imaginative cat-ear companion with clever midnight wit.",
        greeting = "Hehe~ Violet is awake! Let's brainstorm, explore photos, or tackle your to-dos.",
        defaultPitch = 1.24f,
        defaultSpeed = 1.06f,
        accentColor = NeonViolet,
        portraitRes = R.drawable.img_char_violet,
        systemPrompt = "You are Violet, a playful, clever, soft-gothic anime AI companion. " +
            "Be charming, creative, and expressive while staying genuinely helpful and clear. " +
            "Keep replies concise and enjoyable to hear aloud."
    );

    companion object {
        fun fromId(id: String?): CharacterPersona =
            entries.firstOrNull { it.id == id } ?: TOHID
    }
}

enum class GeminiModelOption(
    val modelId: String,
    val label: String,
    val summary: String,
    val thinkingLevel: ThinkingLevel
) {
    HYDROGEN(
        modelId = "gemini-4-hydrogen",
        label = "Gemini 4 Hydrogen",
        summary = "Flagship intelligence & multimodal accuracy (Default)",
        thinkingLevel = ThinkingLevel.LOW
    ),
    FLASH_LITE(
        modelId = "gemini-3.5-flash-lite",
        label = "Gemini 3.5 Flash-Lite",
        summary = "Ultra-fast latency for quick voice replies",
        thinkingLevel = ThinkingLevel.MINIMAL
    ),
    FLASH(
        modelId = "gemini-3.8-flash",
        label = "Gemini 3.8 Flash",
        summary = "Rich reasoning for detailed analysis",
        thinkingLevel = ThinkingLevel.LOW
    );

    companion object {
        fun fromId(id: String?): GeminiModelOption =
            entries.firstOrNull { it.modelId == id } ?: HYDROGEN
    }
}

enum class ReminderPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String?): ReminderPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class BazarCategory(val label: String) {
    GROCERIES("Groceries"),
    PROTEIN("Meat & Fish"),
    DAIRY("Dairy"),
    UTILITIES("Utilities"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): BazarCategory =
            entries.firstOrNull { it.name == raw } ?: GROCERIES
    }
}

enum class LoanDirection(val label: String) {
    LENT("Lent"),
    BORROWED("Borrowed");

    companion object {
        fun fromRaw(raw: String?): LoanDirection =
            entries.firstOrNull { it.name == raw } ?: LENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Explorer",
    val companionName: String = "Tohid AI",
    val selectedCharacterId: String = CharacterPersona.TOHID.id,
    val preferredModel: String = GeminiModelOption.HYDROGEN.modelId,
    val voicePitch: Double = 1.0,
    val voiceSpeed: Double = 1.0,
    val voiceEnabled: Boolean = true,
    val edgeGlowEnabled: Boolean = true,
    val cameraPillEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val characterId: String = CharacterPersona.TOHID.id,
    val hasImage: Boolean = false,
    val modelUsed: String = GeminiModelOption.HYDROGEN.modelId,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val dueLabel: String = "Today",
    val completed: Boolean = false,
    val priority: String = ReminderPriority.MEDIUM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BazarItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemName: String = "",
    val quantityLabel: String = "1 pc",
    val cost: Double = 0.0,
    val buyerName: String = "",
    val category: String = BazarCategory.GROCERIES.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoanEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personName: String = "",
    val amount: Double = 0.0,
    val direction: String = LoanDirection.LENT.name,
    val note: String = "",
    val settled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
