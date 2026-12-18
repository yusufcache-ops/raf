package com.lexi.raf.data

import android.graphics.Color
import android.graphics.Paint
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.io.IOException

/** Deneme dosyaları için kısa bir MP4 video üretir (telefonun donanım kodlayıcısıyla). */
object SampleVideo {
    fun write(out: File, w: Int = 640, h: Int = 360, seconds: Int = 4, fps: Int = 30) {
        out.parentFile?.mkdirs()
        val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 1_500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var muxer: MediaMuxer? = null
        try {
            codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = codec.createInputSurface()
            codec.start()
            val mx = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).also { muxer = it }
            var track = -1
            var frameOut = 0L
            val info = MediaCodec.BufferInfo()
            fun drain(end: Boolean) {
                if (end) codec.signalEndOfInputStream()
                val deadline = System.currentTimeMillis() + 5000
                while (true) {
                    val idx = codec.dequeueOutputBuffer(info, 10_000)
                    when {
                        idx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!end || System.currentTimeMillis() > deadline) return
                        idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { track = mx.addTrack(codec.outputFormat); mx.start() }
                        idx >= 0 -> {
                            val buf = codec.getOutputBuffer(idx)
                            val config = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                            if (!config && info.size > 0 && track >= 0 && buf != null) {
                                // Kare zamanlarını sabit hızda yaz (yüzey zaman damgaları çizim hızına bağlı)
                                info.presentationTimeUs = frameOut++ * 1_000_000L / fps
                                buf.position(info.offset); buf.limit(info.offset + info.size)
                                mx.writeSampleData(track, buf, info)
                            }
                            codec.releaseOutputBuffer(idx, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                        }
                    }
                }
            }
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            val total = seconds * fps
            for (i in 0 until total) {
                val t = i.toFloat() / total
                val c = surface.lockHardwareCanvas()
                c.drawColor(Color.rgb((20 + 60 * t).toInt(), 16, (40 + 120 * (1 - t)).toInt()))
                p.color = Color.rgb(183, 156, 255)
                c.drawCircle(80f + (w - 160) * t, h / 2f + 80f * kotlin.math.sin(t * 12f), 46f, p)
                p.color = Color.WHITE; p.textSize = 42f; p.isFakeBoldText = true
                c.drawText("Raf deneme videosu", 40f, 70f, p)
                p.textSize = 28f; p.isFakeBoldText = false
                c.drawText("%.1f sn".format(i.toFloat() / fps), 40f, h - 36f, p)
                surface.unlockCanvasAndPost(c)
                drain(false)
            }
            drain(true)
            if (track < 0) throw IOException("Video kodlanamadı")
        } catch (e: Exception) {
            out.delete(); throw e
        } finally {
            runCatching { codec.stop() }; runCatching { codec.release() }
            runCatching { muxer?.stop() }; runCatching { muxer?.release() }
        }
    }
}
