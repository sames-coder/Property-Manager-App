package dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner.idCard

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.media.Image
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.ByteArrayOutputStream

// ═══════════════════════════════════════════════════════════════════════════
//  FaceCropper — ID kartadagi shaxs rasmini aniqlab kesib oluvchi modul
// ═══════════════════════════════════════════════════════════════════════════

object FaceCropper {

    private val detector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setMinFaceSize(0.10f)
                .build()
        )
    }

    /** ID-foto proportsiyasi (kenglik:balandlik), odatiy pasport foto ≈ 3:4 */
    private const val TARGET_ASPECT_RATIO = 3f / 4f
    private const val TARGET_OUTPUT_WIDTH = 480

    // ════════════════════════════════════════════════════════════════
    //  PUBLIC API
    // ════════════════════════════════════════════════════════════════

    /**
     * Berilgan bitmap ichidan eng katta (asosiy) yuzni topib, atrofini
     * ID-foto uchun mos proportsiyada kesib qaytaradi.
     *
     * @param onResult kesilgan bitmap (yuz topilmasa yoki xato bo'lsa — null).
     *   Chaqiruv ML Kit'ning ichki listener oqimida bo'ladi — UI holatini
     *   yangilashdan oldin asosiy (`main`) oqimga o'tkazib olish chaqiruvchi
     *   tomonda (IdCardScanner) qilinadi.
     */
    fun extractFace(bitmap: Bitmap, onResult: (Bitmap?) -> Unit) {
        val input = InputImage.fromBitmap(bitmap, 0)
        detector.process(input)
            .addOnSuccessListener { faces ->
                val best = faces.maxByOrNull {
                    it.boundingBox.width().toLong() * it.boundingBox.height()
                }
                onResult(best?.let { runCatching { cropAroundFace(bitmap, it) }.getOrNull() })
            }
            .addOnFailureListener { onResult(null) }
    }

    /**
     * CameraX [ImageProxy]ni to'g'ri burilgan [Bitmap]ga aylantiradi.
     * Ham JPEG (ImageCapture natijasi), ham YUV_420_888 (ImageAnalysis
     * natijasi) formatlarini qo'llab-quvvatlaydi — shu bois bitta utilita
     * ikkala oqim uchun ham ishlatiladi.
     */
    @OptIn(ExperimentalGetImage::class)
    fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap? {
        val decoded = when (imageProxy.format) {
            ImageFormat.JPEG -> decodeJpeg(imageProxy)
            else -> decodeYuv(imageProxy)
        } ?: return null

        val rotation = imageProxy.imageInfo.rotationDegrees
        return if (rotation != 0) rotate(decoded, rotation) else decoded
    }

    // ════════════════════════════════════════════════════════════════
    //  Kesish logikasi
    // ════════════════════════════════════════════════════════════════

    private fun cropAroundFace(source: Bitmap, face: Face): Bitmap {
        val box = face.boundingBox

        // Yuz atrofida bo'sh joy: yonlardan, peshona/soch va yelka uchun.
        // Bu nisbatlar real ID-foto kompozitsiyasiga yaqinlashtirish uchun
        // tanlangan (yuzning o'zi kadrning markaziy ~55-60% qismini egallaydi).
        val padX = box.width() * 0.7f
        val padTop = box.height() * 0.9f
        val padBottom = box.height() * 1.3f

        var left = box.left - padX
        var top = box.top - padTop
        var right = box.right + padX
        var bottom = box.bottom + padBottom

        // Maqsadli proportsiyaga (3:4) markazni saqlagan holda moslashtirish
        val curW = right - left
        val curH = bottom - top
        val curRatio = curW / curH

        if (curRatio > TARGET_ASPECT_RATIO) {
            val newH = curW / TARGET_ASPECT_RATIO
            val diff = (newH - curH) / 2f
            top -= diff
            bottom += diff
        } else {
            val newW = curH * TARGET_ASPECT_RATIO
            val diff = (newW - curW) / 2f
            left -= diff
            right += diff
        }

        val l = left.toInt().coerceIn(0, source.width - 1)
        val t = top.toInt().coerceIn(0, source.height - 1)
        val r = right.toInt().coerceIn(l + 1, source.width)
        val b = bottom.toInt().coerceIn(t + 1, source.height)

        val cropped = Bitmap.createBitmap(source, l, t, r - l, b - t)

        // Standart o'lchamga keltirish (yuqori sifatli bilinear filtr bilan) —
        // turli qurilmalarda izchil natija olish uchun.
        val targetHeight = (TARGET_OUTPUT_WIDTH / TARGET_ASPECT_RATIO).toInt()
        return Bitmap.createScaledBitmap(cropped, TARGET_OUTPUT_WIDTH, targetHeight, true)
    }

    // ════════════════════════════════════════════════════════════════
    //  ImageProxy → Bitmap dekodlash
    // ════════════════════════════════════════════════════════════════

    private fun decodeJpeg(imageProxy: ImageProxy): Bitmap? {
        val buffer = imageProxy.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    @OptIn(ExperimentalGetImage::class)
    private fun decodeYuv(imageProxy: ImageProxy): Bitmap? {
        val image = imageProxy.image ?: return null
        val nv21 = yuv420888ToNv21(image)
        val yuvImage = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, image.width, image.height), 95, out)
        val bytes = out.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /**
     * YUV_420_888'ni NV21 formatiga aylantiradi.
     *
     * Diqqat: ba'zi qurilmalarda U/V tekisliklari interleaved bo'ladi
     * (pixelStride == 2), shuning uchun oddiy `buffer.get(byteArray)` bulk
     * chaqiruvi YETARLI EMAS — har bir piksel row/pixel stride'ga qarab
     * alohida o'qiladi. Bu — ko'plab "rangli chiziqlar" buglarining sababi
     * bo'lgan keng tarqalgan xato, shu yerda to'g'ri hal qilingan.
     */
    private fun yuv420888ToNv21(image: Image): ByteArray {
        val width = image.width
        val height = image.height
        val nv21 = ByteArray(width * height + 2 * (width / 2) * (height / 2))

        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        var pos = 0
        val yBuffer = yPlane.buffer
        if (yPlane.pixelStride == 1 && yPlane.rowStride == width) {
            yBuffer.get(nv21, 0, width * height)
            pos = width * height
        } else {
            for (row in 0 until height) {
                val rowStart = row * yPlane.rowStride
                for (col in 0 until width) {
                    nv21[pos++] = yBuffer.get(rowStart + col * yPlane.pixelStride)
                }
            }
        }

        val chromaHeight = height / 2
        val chromaWidth = width / 2
        val uBuffer = uPlane.buffer
        val vBuffer = vPlane.buffer

        for (row in 0 until chromaHeight) {
            val uRowStart = row * uPlane.rowStride
            val vRowStart = row * vPlane.rowStride
            for (col in 0 until chromaWidth) {
                // NV21 = VU interleaved
                nv21[pos++] = vBuffer.get(vRowStart + col * vPlane.pixelStride)
                nv21[pos++] = uBuffer.get(uRowStart + col * uPlane.pixelStride)
            }
        }

        return nv21
    }
}