package com.example.a8319schedule.data

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.coroutines.flow.map

/**
 * AI助手设置
 */
data class AISettings(
    val apiKey: String = "",
    val model: String = "",
    val baseUrl: String = "",
    val enabled: Boolean = false,
    val systemPrompt: String = "",
    // 预设配置名称
    val presetName: String = ""
)

/**
 * 预设模型配置
 */
data class ModelPreset(
    val name: String,
    val baseUrl: String,
    val defaultModel: String,
    val description: String
)

/**
 * 内置预设模型
 */
object ModelPresets {
    val presets = listOf(
        // OpenAI
        ModelPreset(
            name = "OpenAI",
            baseUrl = "https://api.openai.com/v1",
            defaultModel = "gpt-3.5-turbo",
            description = "OpenAI官方API"
        ),
        // 硅基流动（很多模型）
        ModelPreset(
            name = "硅基流动",
            baseUrl = "https://api.siliconflow.cn/v1",
            defaultModel = "Qwen/Qwen2.5-7B-Instruct",
            description = "平价中转，支持多种模型"
        ),
        // 智谱AI
        ModelPreset(
            name = "智谱AI",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4",
            defaultModel = "glm-4-flash",
            description = "智谱清言GLM-4"
        ),
        // 阿里云百炼
        ModelPreset(
            name = "阿里云百炼",
            baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
            defaultModel = "qwen-turbo",
            description = "通义千问系列"
        ),
        // 百度千帆
        ModelPreset(
            name = "百度千帆",
            baseUrl = "https://qianfan.baidubce.com/v2/chat/completions",
            defaultModel = "ernie-4.0-8k-latest",
            description = "文心一言4.0"
        ),
        // 自定义
        ModelPreset(
            name = "自定义",
            baseUrl = "",
            defaultModel = "",
            description = "手动输入API地址和模型名"
        )
    )
}

/**
 * 聊天消息
 */
@Serializable
data class ChatMessage(
    val id: String = System.currentTimeMillis().toString(),
    val role: String,  // "user" | "assistant" | "system" | "tool"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val toolCalls: List<FunctionCallResult> = emptyList(),
    val toolCallId: String = ""  // role="tool"时需要
)

/**
 * 课程变更操作
 */
enum class ChangeAction {
    ADD, UPDATE, DELETE
}

/**
 * 课程变更
 */
data class CourseChange(
    val action: ChangeAction,
    val courseId: Long? = null,        // UPDATE/DELETE时需要
    val courseInstanceId: String? = null, // 用于定位特定课程实例
    val courseGroupId: String? = null,   // 用于批量操作同一门课程
    val course: Course? = null,          // ADD/UPDATE时需要
    val explanation: String = "",         // 变化说明
    val affectedWeeks: List<Int> = emptyList() // 受影响的周次列表
)

/**
 * AI课程变更解析结果
 */
data class AIParseResult(
    val success: Boolean,
    val changes: List<CourseChange> = emptyList(),
    val message: String = "",
    val rawResponse: String = ""
)

private val Context.aiDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_settings")

/**
 * AI助手设置管理器
 */
class AISettingsManager(private val ctx: Context) {

    companion object {
        private val API_KEY = stringPreferencesKey("api_key")
        private val MODEL = stringPreferencesKey("model")
        private val BASE_URL = stringPreferencesKey("base_url")
        private val ENABLED = booleanPreferencesKey("enabled")
        private val SYSTEM_PROMPT = stringPreferencesKey("system_prompt")
        private val PRESET_NAME = stringPreferencesKey("preset_name")
        private const val ENCRYPTED_PREFS_NAME = "ai_settings_encrypted"
        private const val ENC_KEY_API_KEY = "api_key"
        
        // 默认的系统提示词
        val DEFAULT_SYSTEM_PROMPT = AIAgentPrompt.DEFAULT_PERSONA
    }

    // 加密存储：专门用于保存 API Key
    private val encryptedPrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(ctx)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            ctx,
            ENCRYPTED_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    val settings: Flow<AISettings> = ctx.aiDataStore.data.map { prefs ->
        // 优先从加密存储读取 API Key；若为空则从旧存储迁移
        val encryptedApiKey = encryptedPrefs.getString(ENC_KEY_API_KEY, null)
        val apiKey = if (!encryptedApiKey.isNullOrEmpty()) {
            encryptedApiKey
        } else {
            val legacyKey = prefs[API_KEY] ?: ""
            if (legacyKey.isNotEmpty()) {
                // 迁移：写入加密存储，清除旧存储
                encryptedPrefs.edit().putString(ENC_KEY_API_KEY, legacyKey).apply()
                ctx.aiDataStore.edit { it.remove(API_KEY) }
            }
            legacyKey
        }
        AISettings(
            apiKey = apiKey,
            model = prefs[MODEL] ?: "",
            baseUrl = prefs[BASE_URL] ?: "",
            enabled = prefs[ENABLED] ?: false,
            // 注意：保存设置时可能写入空字符串，空值必须回退到默认提示词，否则会丢失全部前置指令
            systemPrompt = prefs[SYSTEM_PROMPT]?.takeIf { it.isNotBlank() } ?: DEFAULT_SYSTEM_PROMPT,
            presetName = prefs[PRESET_NAME] ?: ""
        )
    }
    
    suspend fun saveApiKey(apiKey: String) {
        encryptedPrefs.edit().putString(ENC_KEY_API_KEY, apiKey).apply()
    }
    
    suspend fun saveModel(model: String) {
        ctx.aiDataStore.edit { prefs ->
            prefs[MODEL] = model
        }
    }
    
    suspend fun saveBaseUrl(baseUrl: String) {
        ctx.aiDataStore.edit { prefs ->
            prefs[BASE_URL] = baseUrl
        }
    }
    
    suspend fun setEnabled(enabled: Boolean) {
        ctx.aiDataStore.edit { prefs ->
            prefs[ENABLED] = enabled
        }
    }
    
    suspend fun saveSystemPrompt(prompt: String) {
        ctx.aiDataStore.edit { prefs ->
            // 空字符串视为“使用默认提示词”，避免把默认前置指令覆盖为空
            if (prompt.isNotBlank()) prefs[SYSTEM_PROMPT] = prompt else prefs.remove(SYSTEM_PROMPT)
        }
    }
    
    suspend fun saveSettings(settings: AISettings) {
        encryptedPrefs.edit().putString(ENC_KEY_API_KEY, settings.apiKey).apply()
        ctx.aiDataStore.edit { prefs ->
            prefs[MODEL] = settings.model
            prefs[BASE_URL] = settings.baseUrl
            prefs[ENABLED] = settings.enabled
            // 空提示词不写入，交由 DEFAULT_SYSTEM_PROMPT 兜底
            if (settings.systemPrompt.isNotBlank()) {
                prefs[SYSTEM_PROMPT] = settings.systemPrompt
            } else {
                prefs.remove(SYSTEM_PROMPT)
            }
            prefs[PRESET_NAME] = settings.presetName
        }
    }
    
    suspend fun savePreset(preset: ModelPreset) {
        ctx.aiDataStore.edit { prefs ->
            prefs[BASE_URL] = preset.baseUrl
            prefs[MODEL] = preset.defaultModel
            prefs[PRESET_NAME] = preset.name
        }
    }
    
    suspend fun resetToDefault() {
        encryptedPrefs.edit().clear().apply()
        ctx.aiDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
