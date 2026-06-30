package com.rork.scribblescan.data

import kotlinx.serialization.Serializable

/**
 * A single completed handwriting scan, persisted to local history.
 *
 * @property imagePath absolute path to the saved JPEG copy of the scanned page
 * @property text the transcribed text returned by the OCR engine
 * @property detectedLanguage human-readable language the model detected
 * @property confidence model self-reported legibility confidence (0..1)
 * @property notes short note about corrections, scribbles, or low-light issues
 */
@Serializable
data class ScanResult(
    val id: String,
    val imagePath: String,
    val text: String,
    val detectedLanguage: String,
    val confidence: Float,
    val notes: String,
    val createdAt: Long,
)

/** Structured payload the OCR model is asked to return. */
@Serializable
data class OcrResponse(
    val text: String = "",
    val language: String = "Unknown",
    val confidence: Float = 0f,
    val notes: String = "",
)
