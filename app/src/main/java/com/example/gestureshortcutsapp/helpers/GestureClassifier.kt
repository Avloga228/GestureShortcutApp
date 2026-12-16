package com.example.gestureshortcutsapp.helpers

import android.content.Context
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class AiPrediction(
    val label: String,
    val confidence: Float,
    val probabilities: FloatArray
)

class GestureClassifier(context: Context) {

    private val tag = "TFLITE_CLASSIFIER"
    private var interpreter: Interpreter? = null

    // Матриця класів, які розрізняє модель (відповідає індексам вихідного тензора [1, 4])
    private val labels = listOf(
        "IDLE",           // 0: Спокій
        "TILT_GESTURE",   // 1: Жест нахилу
        "ACTIVE_MOTION",  // 2: Активний рух / Ходьба
        "ANOMALY_SHAKE"   // 3: Аномалія / Різке струшування
    )

    init {
        try {
            val modelBuffer = loadModelFile(context, "gesture_model.tflite")
            interpreter = Interpreter(modelBuffer)
            Log.d(tag, "Модель gesture_model.tflite успішно завантажена")
        } catch (e: Exception) {
            Log.e(tag, "Помилка завантаження моделі TFLite: ${e.message}")
        }
    }

    // Завантаження файлу моделі з папки assets у нативну пам'ять ByteBuffer
    private fun loadModelFile(context: Context, fileName: String): ByteBuffer {
        val bytes = context.assets.open(fileName).use { it.readBytes() }
        val buffer = ByteBuffer.allocateDirect(bytes.size)
        buffer.order(ByteOrder.nativeOrder())
        buffer.put(bytes)
        buffer.rewind()
        return buffer
    }

    // Виконання прогнозу (Inference) для вікна з 20 вимірів (60 значень Float)
    fun classify(sensorWindow: FloatArray): AiPrediction {
        val currentInterpreter = interpreter
            ?: return AiPrediction("MODEL_ERROR", 0f, FloatArray(4))

        if (sensorWindow.size != 60) {
            return AiPrediction("INVALID_WINDOW", 0f, FloatArray(4))
        }

        // Вхідний тензор [1, 60]
        val input = Array(1) { sensorWindow }
        // Вихідний тензор [1, 4] - масив ймовірностей для 4 класів
        val output = Array(1) { FloatArray(labels.size) }

        currentInterpreter.run(input, output)

        val probs = output[0]
        var maxIdx = 0
        var maxProb = probs[0]
        for (i in 1 until probs.size) {
            if (probs[i] > maxProb) {
                maxProb = probs[i]
                maxIdx = i
            }
        }

        return AiPrediction(
            label = labels[maxIdx],
            confidence = maxProb,
            probabilities = probs
        )
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}