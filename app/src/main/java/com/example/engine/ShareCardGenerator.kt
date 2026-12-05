package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.db.ScoreEntryEntity
import com.example.data.model.ChallengeCode
import com.example.data.model.GameType
import java.io.File
import java.io.FileOutputStream

object ShareCardGenerator {
    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=come.shritechkit.passplay"

    fun createScoreCardBitmap(
        gameTitle: String,
        mvpTitle: String,
        topEntries: List<ScoreEntryEntity>,
        challengeCode: String?
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.parseColor("#0E0720"), Color.parseColor("#1A0B3B"), Color.parseColor("#2A1258")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Decorative neon glow orbs
        val orbPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 139, 92, 246)
        }
        canvas.drawCircle(180f, 220f, 220f, orbPaint1)
        val orbPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 255, 61, 154)
        }
        canvas.drawCircle(900f, 420f, 210f, orbPaint2)

        // Logo header
        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            textSize = 72f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("PASSPLAY", width / 2f, 135f, logoPaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B8A9E8")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(gameTitle.uppercase(), width / 2f, 195f, subtitlePaint)

        // Winner hero card
        val winner = topEntries.firstOrNull()
        val cardRect = RectF(84f, 250f, width - 84f, 620f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                Color.parseColor("#8B5CF6"), Color.parseColor("#FF3D9A"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val crownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 86f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("👑", width / 2f, 355f, crownPaint)

        val winnerNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 68f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${winner?.avatarEmoji ?: "🏆"} ${winner?.playerName ?: "Party Star"}",
            width / 2f,
            455f,
            winnerNamePaint
        )

        val mvpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FEF08A")
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("$mvpTitle · ${winner?.score ?: 0} pts", width / 2f, 540f, mvpPaint)

        // Top 3 Leaderboard rows
        val rowBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#241046") }
        val rankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F3FF")
            textSize = 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22D3EE")
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        val medals = listOf("🥇", "🥈", "🥉")
        topEntries.take(3).forEachIndexed { idx, entry ->
            val topY = 665f + idx * 125f
            val r = RectF(84f, topY, width - 84f, topY + 100f)
            canvas.drawRoundRect(r, 32f, 32f, rowBg)
            canvas.drawText("${medals.getOrElse(idx) { "#" }}  ${entry.avatarEmoji} ${entry.playerName}", 126f, topY + 65f, rankPaint)
            canvas.drawText("${entry.score} pts", width - 126f, topY + 65f, scorePaint)
        }

        // Challenge code pill
        if (!challengeCode.isNullOrBlank()) {
            val pillRect = RectF(160f, 1070f, width - 160f, 1170f)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FBBF24")
            }
            canvas.drawRoundRect(pillRect, 50f, 50f, pillPaint)
            val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0E0720")
                textSize = 40f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("BEAT MY SCORE: $challengeCode", width / 2f, 1134f, codePaint)
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B8A9E8")
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Play PassPlay on Google Play · One Phone. Everyone Plays.", width / 2f, 1260f, footerPaint)
        val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B5CF6")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(PLAY_STORE_URL, width / 2f, 1306f, urlPaint)

        return bitmap
    }

    fun shareScoreCard(
        context: Context,
        bitmap: Bitmap,
        gameType: GameType,
        topScore: Int,
        winnerName: String
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val file = File(dir, "passplay_score_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val code = ChallengeCode.generate(gameType, topScore)
            val shareText = "🎉 $winnerName scored $topScore on PassPlay! Think you can beat it? Enter challenge code $code in PassPlay: $PLAY_STORE_URL"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PassPlay Score"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun saveToGallery(context: Context, bitmap: Bitmap): Boolean {
        return try {
            val filename = "PassPlay_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PassPlay")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
