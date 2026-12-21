package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import com.example.data.ConvertQuality
import com.example.data.SubtitleCue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

object MediaTools {

    suspend fun extractAudioFromVideo(
        context: Context,
        videoUri: Uri,
        baseName: String,
        quality: ConvertQuality,
        folderName: String,
        onProgress: (Float) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanName = baseName.replace(Regex("[^a-zA-Z0-9._\\-\\u0600-\\u06FF ]"), "_").trim().ifBlank { "audio" }
        val fileName = "${cleanName}_${quality.kbps}kbps_${System.currentTimeMillis() % 10000}.m4a"
        val tempOut = File(context.cacheDir, fileName)
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        try {
            extractor.setDataSource(context, videoUri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex == -1 || audioFormat == null) {
                return@withContext Result.failure(IllegalStateException("No audio track found in video"))
            }

            extractor.selectTrack(audioTrackIndex)
            val durationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
            } else 1L

            muxer = MediaMuxer(tempOut.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val bufferSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
            } else {
                256 * 1024
            }
            val buffer = ByteBuffer.allocate(bufferSize)
            val info = MediaCodec.BufferInfo()

            while (true) {
                val readSize = extractor.readSampleData(buffer, 0)
                if (readSize < 0) break
                info.offset = 0
                info.size = readSize
                info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0
                muxer.writeSampleData(outTrack, buffer, info)
                onProgress((info.presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 0.96f))
                extractor.advance()
            }

            muxer.stop()
            muxer.release()
            muxer = null

            val savedPath = publishToMediaStore(
                context = context,
                sourceFile = tempOut,
                displayName = fileName,
                mimeType = "audio/mp4",
                folderName = folderName,
                isVideo = false
            )
            onProgress(1f)
            Result.success(savedPath)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { extractor.release() }
            runCatching { muxer?.release() }
            runCatching { tempOut.delete() }
        }
    }

    suspend fun trimMedia(
        context: Context,
        sourceUri: Uri,
        baseName: String,
        isVideo: Boolean,
        startMs: Long,
        endMs: Long,
        folderName: String,
        onProgress: (Float) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val safeStartUs = (startMs.coerceAtLeast(0L)) * 1000L
        val safeEndUs = (endMs.coerceAtLeast(startMs + 500L)) * 1000L
        val spanUs = (safeEndUs - safeStartUs).coerceAtLeast(1L)
        val ext = if (isVideo) "mp4" else "m4a"
        val mimeOut = if (isVideo) "video/mp4" else "audio/mp4"
        val cleanName = baseName.replace(Regex("[^a-zA-Z0-9._\\-\\u0600-\\u06FF ]"), "_").trim().ifBlank { "clip" }
        val fileName = "${cleanName}_trim_${System.currentTimeMillis() % 10000}.$ext"
        val tempOut = File(context.cacheDir, fileName)

        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        try {
            extractor.setDataSource(context, sourceUri, null)
            val trackMap = mutableMapOf<Int, Int>()
            muxer = MediaMuxer(tempOut.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                val keep = if (isVideo) {
                    mime.startsWith("video/") || mime.startsWith("audio/")
                } else {
                    mime.startsWith("audio/")
                }
                if (keep) {
                    runCatching {
                        val outIdx = muxer.addTrack(fmt)
                        trackMap[i] = outIdx
                        extractor.selectTrack(i)
                    }
                }
            }
            if (trackMap.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No compatible media tracks found"))
            }

            muxer.start()
            extractor.seekTo(safeStartUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            val buffer = ByteBuffer.allocate(1024 * 1024)
            val info = MediaCodec.BufferInfo()
            val firstPtsByTrack = mutableMapOf<Int, Long>()

            while (true) {
                val trackIdx = extractor.sampleTrackIndex
                if (trackIdx < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > safeEndUs) break
                val readSize = extractor.readSampleData(buffer, 0)
                if (readSize < 0) break

                val destTrack = trackMap[trackIdx]
                if (destTrack != null && sampleTime >= safeStartUs - 200_000L) {
                    val basePts = firstPtsByTrack.getOrPut(destTrack) { sampleTime }
                    info.offset = 0
                    info.size = readSize
                    info.presentationTimeUs = (sampleTime - basePts).coerceAtLeast(0L)
                    info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else 0
                    muxer.writeSampleData(destTrack, buffer, info)
                    onProgress(((sampleTime - safeStartUs).toFloat() / spanUs.toFloat()).coerceIn(0f, 0.96f))
                }
                extractor.advance()
            }

            muxer.stop()
            muxer.release()
            muxer = null

            val savedPath = publishToMediaStore(
                context = context,
                sourceFile = tempOut,
                displayName = fileName,
                mimeType = mimeOut,
                folderName = folderName,
                isVideo = isVideo
            )
            onProgress(1f)
            Result.success(savedPath)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { extractor.release() }
            runCatching { muxer?.release() }
            runCatching { tempOut.delete() }
        }
    }

    private fun publishToMediaStore(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        folderName: String,
        isVideo: Boolean
    ): String {
        val safeFolder = folderName.trim().ifBlank { "PulseReel" }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (isVideo) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val relPath = if (isVideo) "Movies/$safeFolder" else "Music/$safeFolder"
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(collection, values)
                ?: throw IllegalStateException("Could not create MediaStore entry")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { inp -> inp.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            "$relPath/$displayName"
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(
                if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_MUSIC
            )
            val targetDir = File(dir, safeFolder).apply { mkdirs() }
            val dest = File(targetDir, displayName)
            sourceFile.copyTo(dest, overwrite = true)
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
            dest.absolutePath
        }
    }

    suspend fun parseSubtitleFile(context: Context, uri: Uri): List<SubtitleCue> = withContext(Dispatchers.IO) {
        val content = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull() ?: return@withContext emptyList()
        parseSubtitleText(content)
    }

    fun parseSubtitleText(raw: String): List<SubtitleCue> {
        val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
            .removePrefix("\uFEFF")
            .replace(Regex("^WEBVTT.*\\n", RegexOption.IGNORE_CASE), "")
        val blocks = normalized.split(Regex("\\n\\s*\\n"))
        val cues = mutableListOf<SubtitleCue>()
        val timeRegex = Regex("(\\d{1,2}:)?(\\d{2}):(\\d{2})[,.](\\d{3})\\s*-->\\s*(\\d{1,2}:)?(\\d{2}):(\\d{2})[,.](\\d{3})")

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val timeIdx = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
            if (timeIdx == -1) continue
            val match = timeRegex.find(lines[timeIdx]) ?: continue
            val startMs = parseTimestampToMs(match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4])
            val endMs = parseTimestampToMs(match.groupValues[5], match.groupValues[6], match.groupValues[7], match.groupValues[8])
            val text = lines.drop(timeIdx + 1)
                .joinToString("\n")
                .replace(Regex("<[^>]+>"), "")
                .trim()
            if (text.isNotEmpty() && endMs > startMs) {
                cues += SubtitleCue(startMs, endMs, text)
            }
        }
        return cues.sortedBy { it.startMs }
    }

    private fun parseTimestampToMs(hStr: String, mStr: String, sStr: String, msStr: String): Long {
        val h = hStr.trimEnd(':').toLongOrNull() ?: 0L
        val m = mStr.toLongOrNull() ?: 0L
        val s = sStr.toLongOrNull() ?: 0L
        val ms = msStr.toLongOrNull() ?: 0L
        return ((h * 3600L) + (m * 60L) + s) * 1000L + ms
    }

    suspend fun extractDominantColor(context: Context, uri: Uri): Color? = withContext(Dispatchers.IO) {
        try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@withContext null

            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var count = 0L
            for (y in 0 until bmp.height step 2) {
                for (x in 0 until bmp.width step 2) {
                    val px = bmp.getPixel(x, y)
                    val r = (px shr 16) and 0xFF
                    val g = (px shr 8) and 0xFF
                    val b = px and 0xFF
                    val lum = (r + g + b) / 3
                    val sat = maxOf(r, g, b) - minOf(r, g, b)
                    if (lum in 35..220 && sat > 20) {
                        rSum += r
                        gSum += g
                        bSum += b
                        count++
                    }
                }
            }
            bmp.recycle()
            if (count == 0L) null else Color(
                red = (rSum / count).toInt().coerceIn(80, 255),
                green = (gSum / count).toInt().coerceIn(60, 240),
                blue = (bSum / count).toInt().coerceIn(80, 255)
            )
        } catch (_: Exception) {
            null
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
    else String.format("%d:%02d", m, s)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}
