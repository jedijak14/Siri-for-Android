package com.example.ai

import android.content.Context
import com.example.model.LocalAiState
import com.example.model.LocalModelOption
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Manages downloading and running the fast lightweight on-device LLM via
 * Google's official LiteRT-LM Kotlin API (`com.google.ai.edge.litertlm`).
 *
 * All Engine and Conversation lifecycle calls run on a single dedicated
 * background executor protected by a Mutex per LiteRT-LM mandates.
 */
class LocalAiManager(private val context: Context) {

    private val executor = Executors.newSingleThreadExecutor()
    private val engineScope = CoroutineScope(SupervisorJob() + executor.asCoroutineDispatcher())
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private var downloadJob: Job? = null
    private var isGenerating = false

    private val modelsDir = File(context.filesDir, "models").apply { mkdirs() }

    private val _state = MutableStateFlow(LocalAiState())
    val state: StateFlow<LocalAiState> = _state.asStateFlow()

    fun modelFile(option: LocalModelOption): File = File(modelsDir, option.fileName)

    fun refreshModelAvailability(option: LocalModelOption, useGpu: Boolean) {
        val file = modelFile(option)
        val exists = file.exists() && file.length() > 10_000_000L
        _state.update {
            it.copy(
                selectedModel = option,
                useGpuBackend = useGpu,
                isDownloaded = exists,
                totalMb = (option.expectedBytes / (1024 * 1024)).toInt(),
                downloadedMb = if (exists) (file.length() / (1024 * 1024)).toInt() else 0,
                isModelReady = engine?.engineConfig?.modelPath == file.absolutePath && conversation != null
            )
        }
    }

    fun startDownload(option: LocalModelOption, useGpu: Boolean) {
        if (_state.value.isDownloading) return
        val targetFile = modelFile(option)
        val partFile = File(modelsDir, "${option.fileName}.part")

        downloadJob?.cancel()
        downloadJob = downloadScope.launch {
            _state.update {
                it.copy(
                    selectedModel = option,
                    isDownloading = true,
                    downloadProgress = 0f,
                    downloadedMb = 0,
                    totalMb = (option.expectedBytes / (1024 * 1024)).toInt(),
                    error = null
                )
            }

            try {
                val request = Request.Builder().url(option.downloadUrl).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Download failed (HTTP ${response.code})")
                    }
                    val body = response.body ?: error("Empty download response")
                    val contentLength = body.contentLength().takeIf { it > 0 } ?: option.expectedBytes
                    val totalMb = (contentLength / (1024 * 1024)).toInt().coerceAtLeast(1)

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var bytesRead: Int
                            var totalRead = 0L
                            var lastUiUpdate = 0L
                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                totalRead += bytesRead
                                val now = System.currentTimeMillis()
                                if (now - lastUiUpdate > 150) {
                                    lastUiUpdate = now
                                    val progress = (totalRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                                    _state.update {
                                        it.copy(
                                            downloadProgress = progress,
                                            downloadedMb = (totalRead / (1024 * 1024)).toInt(),
                                            totalMb = totalMb
                                        )
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                _state.update {
                    it.copy(
                        isDownloading = false,
                        isDownloaded = true,
                        downloadProgress = 1f,
                        downloadedMb = (targetFile.length() / (1024 * 1024)).toInt(),
                        error = null
                    )
                }

                loadModel(option, useGpu)
            } catch (e: CancellationException) {
                partFile.delete()
                _state.update { it.copy(isDownloading = false, downloadProgress = 0f) }
            } catch (e: Exception) {
                partFile.delete()
                _state.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 0f,
                        error = "Download error: ${e.localizedMessage ?: "Network interrupted"}"
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun deleteModel(option: LocalModelOption) {
        engineScope.launch {
            mutex.withLock {
                releaseLocked()
                modelFile(option).delete()
                File(modelsDir, "${option.fileName}.part").delete()
                _state.update {
                    it.copy(
                        isDownloaded = false,
                        isModelReady = false,
                        downloadProgress = 0f,
                        downloadedMb = 0,
                        error = null
                    )
                }
            }
        }
    }

    fun loadModel(option: LocalModelOption, useGpu: Boolean) {
        val file = modelFile(option)
        if (!file.exists()) return
        engineScope.launch {
            mutex.withLock {
                if (engine?.engineConfig?.modelPath == file.absolutePath && conversation != null) {
                    _state.update { it.copy(isModelReady = true, isModelLoading = false) }
                    return@launch
                }
                releaseLocked()
                _state.update { it.copy(isModelLoading = true, error = null) }
                try {
                    val backend = if (useGpu) Backend.GPU() else Backend.CPU()
                    val config = EngineConfig(
                        modelPath = file.absolutePath,
                        backend = backend,
                        cacheDir = context.cacheDir.path
                    )
                    val initialized = Engine(config).also { it.initialize() }
                    engine = initialized
                    conversation = initialized.createConversation(
                        ConversationConfig(
                            systemInstruction = Contents.of(
                                "You are Siri on iOS 27. Give crisp, warm, concise answers (1-3 short paragraphs) without <think> tags. " +
                                    "If the user asks for live tools, include one tag at the end: " +
                                    "[ACTION:weather|city], [ACTION:traffic|destination], [ACTION:maps|place], " +
                                    "[ACTION:search|query], [ACTION:tesla|unlock/lock/climate], [ACTION:timer|seconds], " +
                                    "[ACTION:flashlight|on/off], [ACTION:open_app|name], [ACTION:teams|check], [ACTION:outlook|check], [ACTION:gmail|check], [ACTION:calendar|check]."
                            ),
                            samplerConfig = SamplerConfig(
                                topK = 24,
                                topP = 0.92,
                                temperature = 0.7
                            )
                        )
                    )
                    _state.update {
                        it.copy(
                            isModelLoading = false,
                            isModelReady = true,
                            useGpuBackend = useGpu,
                            error = null
                        )
                    }
                } catch (e: Exception) {
                    // Automatic safe CPU fallback if GPU fails on device
                    if (useGpu) {
                        releaseLocked()
                        try {
                            val cpuConfig = EngineConfig(
                                modelPath = file.absolutePath,
                                backend = Backend.CPU(),
                                cacheDir = context.cacheDir.path
                            )
                            val initialized = Engine(cpuConfig).also { it.initialize() }
                            engine = initialized
                            conversation = initialized.createConversation(
                                ConversationConfig(
                                    systemInstruction = Contents.of(
                                        "You are Siri on iOS 27. Give crisp, direct, helpful answers in 1-3 short paragraphs."
                                    )
                                )
                            )
                            _state.update {
                                it.copy(
                                    isModelLoading = false,
                                    isModelReady = true,
                                    useGpuBackend = false,
                                    error = null
                                )
                            }
                            return@withLock
                        } catch (_: Exception) {
                            releaseLocked()
                        }
                    } else {
                        releaseLocked()
                    }
                    _state.update {
                        it.copy(
                            isModelLoading = false,
                            isModelReady = false,
                            error = "Could not load local AI: ${e.localizedMessage ?: "Unsupported model"}"
                        )
                    }
                }
            }
        }
    }

    suspend fun generateReply(
        prompt: String,
        option: LocalModelOption,
        useGpu: Boolean,
        onStreamingChunk: (String) -> Unit
    ): Result<String> = withContext(engineScope.coroutineContext) {
        mutex.withLock {
            runCatching {
                val file = modelFile(option)
                if (!file.exists()) error("Local AI model is not downloaded yet.")

                if (engine?.engineConfig?.modelPath != file.absolutePath || conversation == null) {
                    releaseLocked()
                    val backend = if (useGpu) Backend.GPU() else Backend.CPU()
                    val config = EngineConfig(
                        modelPath = file.absolutePath,
                        backend = backend,
                        cacheDir = context.cacheDir.path
                    )
                    val initialized = Engine(config).also { it.initialize() }
                    engine = initialized
                    conversation = initialized.createConversation(
                        ConversationConfig(
                            systemInstruction = Contents.of(
                                "You are Siri on iOS 27. Give crisp, warm, concise answers without <think> tags. " +
                                    "For live actions include one tag: [ACTION:weather|city], [ACTION:traffic|destination], " +
                                    "[ACTION:maps|place], [ACTION:search|query], [ACTION:tesla|unlock/lock/climate], " +
                                    "[ACTION:timer|seconds], [ACTION:flashlight|on/off], [ACTION:open_app|name], " +
                                    "[ACTION:teams|check], [ACTION:outlook|check], [ACTION:gmail|check], [ACTION:calendar|check]."
                            ),
                            samplerConfig = SamplerConfig(
                                topK = 24,
                                topP = 0.92,
                                temperature = 0.7
                            )
                        )
                    )
                    _state.update { it.copy(isModelReady = true, isModelLoading = false) }
                }

                val conv = checkNotNull(conversation)
                isGenerating = true
                val sb = StringBuilder()
                try {
                    conv.sendMessageAsync(prompt).collect { chunk ->
                        sb.append(chunk.toString())
                        val cleaned = stripThinkingTags(sb.toString())
                        if (cleaned.isNotEmpty()) {
                            onStreamingChunk(cleaned)
                        }
                    }
                } finally {
                    isGenerating = false
                }
                stripThinkingTags(sb.toString()).ifBlank { "Done." }
            }
        }
    }

    private fun stripThinkingTags(raw: String): String {
        return raw
            .replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<think>[\\s\\S]*$", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private suspend fun releaseLocked() {
        _state.update { it.copy(isModelReady = false) }
        while (isGenerating) {
            runCatching { conversation?.cancelProcess() }
            delay(80)
        }
        runCatching { conversation?.close() }
        conversation = null
        runCatching { engine?.close() }
        engine = null
    }

    fun destroy() {
        downloadJob?.cancel()
        downloadScope.cancel()
        engineScope.launch {
            mutex.withLock {
                releaseLocked()
            }
            executor.shutdown()
        }.invokeOnCompletion {
            engineScope.cancel()
        }
    }
}
