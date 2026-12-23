package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.ImageStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

enum class IllustrationStyle(
    val label: String,
    val promptHint: String,
    val bgStartHex: Int,
    val bgEndHex: Int,
    val accentHex: Int,
    val secondaryHex: Int
) {
    SOFT_WATERCOLOR(
        label = "Aquarelle douce",
        promptHint = "aquarelle lumineuse, tons doux et chaleureux",
        bgStartHex = 0xFFF7F2E8.toInt(),
        bgEndHex = 0xFFE6EFEF.toInt(),
        accentHex = 0xFF0F5F6D.toInt(),
        secondaryHex = 0xFFC58C3B.toInt()
    ),
    CLEAN_EDITORIAL(
        label = "Éditorial clair",
        promptHint = "illustration éditoriale moderne, lignes nettes, lisible",
        bgStartHex = 0xFFFAF8F5.toInt(),
        bgEndHex = 0xFFEBE4D7.toInt(),
        accentHex = 0xFF1F4E5F.toInt(),
        secondaryHex = 0xFFB45309.toInt()
    ),
    MINIMAL_DIAGRAM(
        label = "Schéma épuré",
        promptHint = "visuel minimaliste pédagogique pour discours public",
        bgStartHex = 0xFFF2F6F7.toInt(),
        bgEndHex = 0xFFDCE8EB.toInt(),
        accentHex = 0xFF0D4D58.toInt(),
        secondaryHex = 0xFF3E7C87.toInt()
    ),
    WARM_NATURAL(
        label = "Lumière naturelle",
        promptHint = "lumière naturelle apaisante, composition sobre",
        bgStartHex = 0xFFFBF5EB.toInt(),
        bgEndHex = 0xFFECDAC0.toInt(),
        accentHex = 0xFF7C4A1E.toInt(),
        secondaryHex = 0xFF2B6E73.toInt()
    )
}

sealed interface AiIllustrationResult {
    data class Success(
        val imagePath: String,
        val promptUsed: String,
        val style: IllustrationStyle,
        val isPlaceholder: Boolean
    ) : AiIllustrationResult

    data class Error(val message: String) : AiIllustrationResult
}

/**
 * Single abstraction for all in-app AI illustration generation calls.
 *
 * Currently backed by [PlaceholderAiIllustrationRepository] because Firebase AI Logic
 * was not enabled. Swap in a Firebase AI Logic implementation here once Firebase is activated.
 */
interface AiIllustrationRepository {
    val isPlaceholderMode: Boolean

    suspend fun generateIllustration(
        prompt: String,
        style: IllustrationStyle,
        contextTitle: String = ""
    ): AiIllustrationResult
}

/**
 * Offline placeholder implementation that generates a clearly labeled sample preview card
 * so the illustration workflow remains testable without Firebase or any embedded API key.
 */
class PlaceholderAiIllustrationRepository(
    private val context: Context
) : AiIllustrationRepository {

    override val isPlaceholderMode: Boolean = true

    override suspend fun generateIllustration(
        prompt: String,
        style: IllustrationStyle,
        contextTitle: String
    ): AiIllustrationResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            return@withContext AiIllustrationResult.Error("Veuillez décrire l'illustration souhaitée.")
        }

        // Brief pause so the loading state is clearly perceived without slowing the user down.
        delay(450L)

        val bitmap = renderSamplePlaceholderBitmap(
            prompt = cleanPrompt,
            style = style,
            contextTitle = contextTitle.trim()
        )
        val savedPath = ImageStorageHelper.saveIllustrationBitmap(context, bitmap)
        bitmap.recycle()

        if (savedPath != null) {
            AiIllustrationResult.Success(
                imagePath = savedPath,
                promptUsed = cleanPrompt,
                style = style,
                isPlaceholder = true
            )
        } else {
            AiIllustrationResult.Error("Impossible d'enregistrer l'aperçu local de l'illustration.")
        }
    }

    private fun renderSamplePlaceholderBitmap(
        prompt: String,
        style: IllustrationStyle,
        contextTitle: String
    ): Bitmap {
        val width = 1024
        val height = 640
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Soft paper gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                style.bgStartHex, style.bgEndHex,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle decorative botanical/geometric shapes matching style palette
        val decorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentHex
            alpha = 26
        }
        canvas.drawCircle(width * 0.86f, height * 0.24f, 190f, decorPaint)

        val decorSecondary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.secondaryHex
            alpha = 32
        }
        canvas.drawCircle(width * 0.14f, height * 0.86f, 210f, decorSecondary)

        val wavePath = Path().apply {
            moveTo(0f, height * 0.78f)
            cubicTo(
                width * 0.28f, height * 0.68f,
                width * 0.62f, height * 0.90f,
                width.toFloat(), height * 0.74f
            )
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentHex
            alpha = 20
        }
        canvas.drawPath(wavePath, wavePaint)

        // Inner framed card
        val cardRect = RectF(48f, 48f, width - 48f, height - 48f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(228, 255, 255, 255)
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 3f
            color = style.accentHex
            alpha = 85
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, borderPaint)

        // Prominent placeholder disclosure pill
        val badgeRect = RectF(88f, 84f, 648f, 140f)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFEF3C7.toInt()
        }
        canvas.drawRoundRect(badgeRect, 28f, 28f, badgePaint)
        val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0xFFD97706.toInt()
        }
        canvas.drawRoundRect(badgeRect, 28f, 28f, badgeBorder)

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF92400E.toInt()
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("APERÇU EXEMPLE  •  FIREBASE REQUIS", 114f, 120f, badgeTextPaint)

        // Style tag on the right
        val styleTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentHex
            textSize = 23f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(style.label, width - 88f, 120f, styleTextPaint)

        // Main prompt preview text (wrapped cleanly)
        val promptPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1F2933.toInt()
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val clippedPrompt = if (prompt.length > 150) prompt.take(147) + "…" else prompt
        val layout = StaticLayout.Builder.obtain(
            clippedPrompt,
            0,
            clippedPrompt.length,
            promptPaint,
            width - 176
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(8f, 1.05f)
            .setMaxLines(4)
            .build()

        canvas.save()
        canvas.translate(88f, 200f)
        layout.draw(canvas)
        canvas.restore()

        // Optional context line
        if (contextTitle.isNotBlank()) {
            val ctxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = style.accentHex
                textSize = 26f
            }
            val safeCtx = if (contextTitle.length > 64) contextTitle.take(61) + "…" else contextTitle
            canvas.drawText("Sujet : $safeCtx", 88f, height - 154f, ctxPaint)
        }

        // Bottom honest explanatory caption
        val footerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentHex
            alpha = 60
            strokeWidth = 2f
        }
        canvas.drawLine(88f, height - 122f, width - 88f, height - 122f, footerLinePaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF52606D.toInt()
            textSize = 23f
        }
        canvas.drawText(
            "Illustration générée à titre d'exemple. Activez Firebase pour la génération Gemini.",
            88f,
            height - 82f,
            footerPaint
        )

        return bitmap
    }
}
