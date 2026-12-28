package com.androdive.app.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Captures the Android display via MediaProjection and emits downscaled JPEG frames
 * at a throttled frame rate for low-latency streaming to Gemini Live.
 */
class ScreenStreamer(
    private val context: Context,
    private val mediaProjection: MediaProjection,
    private val fps: Int,
    private val onFrame: (ByteArray) -> Unit,
    private val onProjectionStopped: () -> Unit
) {
    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var imageReader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var lastFrameAtMs = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stop()
            onProjectionStopped()
        }
    }

    /**
     * Starts capturing the device display via VirtualDisplay and emitting JPEG frames.
     */
    fun start() {
        val metrics = context.resources.displayMetrics
        val captureWidth = metrics.widthPixels
        val captureHeight = metrics.heightPixels
        val densityDpi = metrics.densityDpi

        val thread = HandlerThread("AndrodiveScreenCapture").also { it.start() }
        val bgHandler = Handler(thread.looper)
        handlerThread = thread
        handler = bgHandler

        mediaProjection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))

        val reader = ImageReader.newInstance(captureWidth, captureHeight, PixelFormat.RGBA_8888, 2)
        imageReader = reader

        val minIntervalMs = 1000L / fps.coerceIn(1, 4)
        reader.setOnImageAvailableListener({ r ->
            val image = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val now = System.currentTimeMillis()
                if (now - lastFrameAtMs < minIntervalMs) {
                    return@setOnImageAvailableListener
                }
                lastFrameAtMs = now

                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * captureWidth

                val paddedBitmap = Bitmap.createBitmap(
                    captureWidth + rowPadding / pixelStride,
                    captureHeight,
                    Bitmap.Config.ARGB_8888
                )
                paddedBitmap.copyPixelsFromBuffer(buffer)

                val cropped = if (rowPadding == 0) {
                    paddedBitmap
                } else {
                    Bitmap.createBitmap(paddedBitmap, 0, 0, captureWidth, captureHeight).also {
                        paddedBitmap.recycle()
                    }
                }

                val scaled = scaleDown(cropped, maxDim = 720)
                if (scaled !== cropped) {
                    cropped.recycle()
                }

                val jpeg = ByteArrayOutputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 65, out)
                    scaled.recycle()
                    out.toByteArray()
                }
                onFrame(jpeg)
            } finally {
                image.close()
            }
        }, bgHandler)

        virtualDisplay = mediaProjection.createVirtualDisplay(
            "AndrodiveDisplay",
            captureWidth,
            captureHeight,
            densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            bgHandler
        )
    }

    /**
     * Releases VirtualDisplay, ImageReader, background thread, and MediaProjection resources.
     */
    fun stop() {
        runCatching { mediaProjection.unregisterCallback(projectionCallback) }
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        handlerThread?.quitSafely()
        handlerThread = null
        handler = null
        runCatching { mediaProjection.stop() }
    }

    private fun scaleDown(source: Bitmap, maxDim: Int): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxDim) return source
        val scale = maxDim.toFloat() / longest
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
