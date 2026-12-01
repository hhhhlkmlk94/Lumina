package com.example.lumina.core.ml

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.nio.LongBuffer
import java.security.MessageDigest

class PhishingDetector(private val context: Context) {
    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initMutex = Mutex()

    @Volatile
    private var session: OrtSession? = null

    @Volatile
    private var tokenizer: WordPieceTokenizer? = null

    @Volatile
    private var isInitialized = false

    @Volatile
    private var initAttempted = false

    init {
        // Warm up model extraction and ONNX session off the main thread.
        initScope.launch {
            ensureInitialized()
        }
    }

    private suspend fun ensureInitialized(): Boolean {
        if (isInitialized) return true
        if (initAttempted) return false
        return initMutex.withLock {
            if (isInitialized) return@withLock true
            if (initAttempted) return@withLock false
            initAttempted = true
            withContext(Dispatchers.IO) {
                try {
                    val modelName = "urlbert_phishing.onnx"
                    val dataName = "$modelName.data"
                    val prefs = context.getSharedPreferences("lumina_ml_prefs", Context.MODE_PRIVATE)

                    val modelFile = File(context.filesDir, modelName)
                    val dataFile = File(context.filesDir, dataName)

                    syncAssetIfChanged(modelName, modelFile, prefs, required = true)
                    syncAssetIfChanged(dataName, dataFile, prefs, required = false)

                    session = env.createSession(modelFile.absolutePath)
                    tokenizer = WordPieceTokenizer.loadFromAssets(context, "vocab.txt")
                    isInitialized = true
                    Log.d("PhishingDetector", "Model loaded successfully ($modelName)")
                    true
                } catch (e: Exception) {
                    Log.e("PhishingDetector", "Failed to load phishing model: ${e.message}")
                    isInitialized = false
                    false
                }
            }
        }
    }

    private fun syncAssetIfChanged(
        assetName: String,
        targetFile: File,
        prefs: SharedPreferences,
        required: Boolean
    ) {
        val hashKey = "asset_sha256_$assetName"
        val lenKey = "asset_len_$assetName"
        val (expectedHash, expectedLen) = try {
            computeAssetDigest(assetName)
        } catch (e: FileNotFoundException) {
            if (required) throw e
            targetFile.delete()
            prefs.edit().remove(hashKey).remove(lenKey).apply()
            return
        }

        val savedHash = prefs.getString(hashKey, null)
        val savedLen = prefs.getLong(lenKey, -1L)
        if (targetFile.exists() && targetFile.length() == expectedLen && savedHash == expectedHash && savedLen == expectedLen) {
            return
        }

        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        context.assets.open(assetName).use { input ->
            FileOutputStream(tmpFile).use { output ->
                input.copyTo(output)
            }
        }
        if (targetFile.exists()) {
            targetFile.delete()
        }
        if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
        }
        prefs.edit()
            .putString(hashKey, expectedHash)
            .putLong(lenKey, expectedLen)
            .commit()
    }

    private fun computeAssetDigest(assetName: String): Pair<String, Long> {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        var totalBytes = 0L
        context.assets.open(assetName).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
                totalBytes += read
            }
        }
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        return hex to totalBytes
    }

    suspend fun predict(url: String): Boolean = withContext(Dispatchers.Default) {
        if (!ensureInitialized()) {
            Log.w("PhishingDetector", "Prediction skipped: Model not initialized")
            return@withContext false
        }

        val currentSession = session ?: return@withContext false
        val currentTokenizer = tokenizer ?: return@withContext false

        try {
            val tokens = mutableListOf<String>()
            tokens.add("[CLS]")
            tokens.addAll(currentTokenizer.tokenize(url))
            tokens.add("[SEP]")

            val maxLen = 64
            val inputIds = LongArray(maxLen) { 0L }
            val attentionMask = LongArray(maxLen) { 0L }
            val tokenTypeIds = LongArray(maxLen) { 0L }

            val tokenIds = currentTokenizer.convertTokensToIds(tokens)
            for (i in 0 until minOf(tokenIds.size, maxLen)) {
                inputIds[i] = tokenIds[i].toLong()
                attentionMask[i] = 1L
            }

            val shape = longArrayOf(1, maxLen.toLong())
            val inputTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(inputIds), shape)
            val maskTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(attentionMask), shape)
            val typeTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(tokenTypeIds), shape)

            val inputs = mutableMapOf<String, OnnxTensor>()
            val expectedInputs = currentSession.inputNames

            if (expectedInputs.contains("input_ids")) inputs["input_ids"] = inputTensor
            if (expectedInputs.contains("attention_mask")) inputs["attention_mask"] = maskTensor
            if (expectedInputs.contains("token_type_ids")) inputs["token_type_ids"] = typeTensor
            if (expectedInputs.contains("input.1") && !inputs.containsKey("input_ids")) inputs["input.1"] = inputTensor

            try {
                currentSession.run(inputs).use { results ->
                    val output = results[0].value as Array<FloatArray>
                    val logits = output[0]
                    if (logits.size >= 2) logits[1] > logits[0] else false
                }
            } finally {
                inputTensor.close()
                maskTensor.close()
                typeTensor.close()
            }
        } catch (e: Exception) {
            Log.e("PhishingDetector", "Inference failed: ${e.message}")
            false
        }
    }

    fun close() {
        runCatching {
            initScope.cancel()
            session?.close()
            env.close()
        }.onFailure { e ->
            Log.e("PhishingDetector", "Error closing session: ${e.message}")
        }
    }
}
