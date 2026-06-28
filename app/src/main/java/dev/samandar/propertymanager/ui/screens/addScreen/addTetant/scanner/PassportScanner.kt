package dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner

import android.util.Size
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner.idCard.FaceCropper
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner.idCard.IdCardParser
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner.idCard.ParsedIdCardData
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import androidx.compose.ui.geometry.Size as ComposeSize
import dev.samandar.propertymanager.R

// ── Konstantalar ─────────────────────────────────────────────────────────

/** Bir xil karta raqami ketma-ket nechta kadrda tasdiqlangach qabul qilinadi */
private const val MIN_CONFIDENCE_HITS = 3

/** Kadrlar orasidagi minimal interval (ms) */
private const val ANALYSIS_COOLDOWN_MS = 350L

/** Avtofokus davriyligini (ms) */
private const val AUTOFOCUS_INTERVAL_MS = 2_500L

// ═══════════════════════════════════════════════════════════════════════════
//  IdCardScanner — asosiy Composable
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun IdCardScanner(onResult: (ParsedIdCardData) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current

    val cameraExecutor = remember { Executors.newSingleThreadScheduledExecutor() }
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    val scanState = remember { ScanStabilityTracker() }
    val resultDelivered = remember { AtomicBoolean(false) }

    var isCameraReady by remember { mutableStateOf(false) }
    var scanHint by remember { mutableStateOf(ScanHint.ALIGN_CARD) }
    var scanProgress by remember { mutableFloatStateOf(0f) }
    var camera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdownNow()
            recognizer.close()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // ── Kamera preview ────────────────────────────────────────────────
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    // TextureView — ModalBottomSheet/animatsiya ichida to'g'ri ishlaydi
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                val mainExecutor = ContextCompat.getMainExecutor(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()

                    // ID karta matni kichik — minimum 1920×1080 talab qilinadi.
                    // Bu faqat OCR TAHLIL oqimi (Preview/ImageAnalysis) uchun —
                    // yakuniy foto sifat uchun ImageCapture o'zining (odatda undan
                    // ancha yuqori) tabiiy sensor rezolyutsiyasidan foydalanadi.
                    val analysisResolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(1920, 1080),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .setAspectRatioStrategy(
                            AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                        )
                        .build()

                    val preview = Preview.Builder()
                        .setResolutionSelector(analysisResolutionSelector)
                        .build()
                        .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setResolutionSelector(analysisResolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                        .build()

                    // Yakuniy, yuqori sifatli statik rasm — faqat OCR tasdiqlangach,
                    // FAQAT BIR MARTA chaqiriladi (yuzni kesib olish uchun).
                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setFlashMode(ImageCapture.FLASH_MODE_AUTO)
                        .build()

                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        analyzeIdCardFrame(
                            imageProxy = imageProxy,
                            recognizer = recognizer,
                            resultAlreadyDelivered = resultDelivered.get(),
                            scanState = scanState,
                            onProgressUpdate = { progress ->
                                mainExecutor.execute { scanProgress = progress }
                            },
                            onHintChange = { hint ->
                                mainExecutor.execute { scanHint = hint }
                            },
                            onConfirmed = { ocrResult ->
                                // Matn ma'lumotlari tasdiqlandi. Endi shu (past
                                // sifatli tahlil) kadr o'rniga yuqori sifatli
                                // rasmga o'tib, undan yuz kesib olinadi.
                                if (resultDelivered.compareAndSet(false, true)) {
                                    mainExecutor.execute {
                                        scanHint = ScanHint.PROCESSING
                                        finalizeWithHighQualityPhoto(
                                            ocrResult = ocrResult,
                                            imageCapture = imageCapture,
                                            executor = cameraExecutor,
                                            onHintChange = { hint ->
                                                mainExecutor.execute { scanHint = hint }
                                            },
                                            onFinalResult = { finalData ->
                                                mainExecutor.execute { onResult(finalData) }
                                            },
                                        )
                                    }
                                }
                            }
                        )
                    }

                    try {
                        cameraProvider.unbindAll()
                        val boundCamera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis,
                            imageCapture
                        )
                        camera = boundCamera

                        // Dastlabki fokus
                        boundCamera.triggerAutofocus(previewView)

                        // Davriy refokus
                        cameraExecutor.scheduleWithFixedDelay(
                            { camera?.triggerAutofocus(previewView) },
                            AUTOFOCUS_INTERVAL_MS,
                            AUTOFOCUS_INTERVAL_MS,
                            TimeUnit.MILLISECONDS
                        )

                        mainExecutor.execute { isCameraReady = true }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, mainExecutor)

                previewView
            }
        )

        // ── ID karta skanerlash oynachasi ─────────────────────────────────
        IdCardOverlay(modifier = Modifier.fillMaxSize())

        // ── Yuklanish ────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = !isCameraReady,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                color = Color.White,
                strokeWidth = 3.dp
            )
        }

        // ── Progress va yo'riqnoma ────────────────────────────────────────
        AnimatedVisibility(
            visible = isCameraReady,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Progress bar (nechta kadr tasdiqlandi)
                if (scanProgress > 0f && scanHint != ScanHint.SUCCESS && scanHint != ScanHint.PROCESSING) {
                    LinearProgressIndicator(
                        progress = { scanProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        color = Color(0xFF4CAF50),
                        trackColor = Color.White.copy(alpha = 0.3f),
                    )
                }
                ScanHintBanner(hint = scanHint)
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  Yakuniy bosqich — yuqori sifatli foto + yuz kesish
// ═══════════════════════════════════════════════════════════════════════════

/**
 * Karta matni tasdiqlangandan keyin chaqiriladi: yuqori sifatli statik
 * rasm oladi ([ImageCapture]), undan [FaceCropper] yordamida yuzni
 * kesib oladi va yakuniy natijani qaytaradi.
 *
 * Diqqat: [onHintChange] va [onFinalResult] o'zlari kerakli oqimga
 * (`mainExecutor.execute`) o'tkazib olinadi — bu funksiya ichidagi
 * callback'lar qaysi thread'da chaqirilishini taxmin qilmaydi.
 */
private fun finalizeWithHighQualityPhoto(
    ocrResult: ParsedIdCardData,
    imageCapture: ImageCapture,
    executor: Executor,
    onHintChange: (ScanHint) -> Unit,
    onFinalResult: (ParsedIdCardData) -> Unit,
) {
    imageCapture.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
        override fun onCaptureSuccess(image: ImageProxy) {
            val bitmap = try {
                FaceCropper.imageProxyToBitmap(image)
            } catch (e: Exception) {
                null
            } finally {
                image.close()
            }

            if (bitmap == null) {
                // Rasmni dekodlab bo'lmadi — baribir matn natijasini qaytaramiz,
                // foydalanuvchi keyinroq qo'lda rasm yuklashi mumkin bo'ladi.
                onHintChange(ScanHint.SUCCESS)
                onFinalResult(ocrResult)
                return
            }

            FaceCropper.extractFace(bitmap) { faceBitmap ->
                onHintChange(ScanHint.SUCCESS)
                onFinalResult(ocrResult.copy(faceBitmap = faceBitmap))
            }
        }

        override fun onError(exception: ImageCaptureException) {
            // Yuqori sifatli rasm olinmadi (masalan kamera band) —
            // baribir matn natijasini qaytaramiz, skanerlashni bloklamaymiz.
            onHintChange(ScanHint.SUCCESS)
            onFinalResult(ocrResult)
        }
    })
}

// ═══════════════════════════════════════════════════════════════════════════
//  ID karta skanerlash oynachasi
// ═══════════════════════════════════════════════════════════════════════════

/**
 * ID karta proportsiyasiga mos viewfinder.
 *
 * ID-1 (ISO/IEC 7810) o'lchami: 85.6mm × 53.98mm ≈ 1.586:1
 * Kredit karta bilan bir xil o'lcham.
 *
 * Qo'shimcha: pastki qismda MRZ zona belgisi (<<< chiziq)
 */
@Composable
private fun IdCardOverlay(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "idScan")
    val scanLineY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanLine"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // ID karta proportsiyasi: 85.6 / 53.98 ≈ 1.586
        // Ekranning 90% kengligini egallasin
        val cardW = w * 0.90f
        val cardH = cardW / 1.586f
        val left = (w - cardW) / 2f
        val top = h * 0.20f
        val right = left + cardW
        val bottom = top + cardH

        val rect = Rect(left, top, right, bottom)
        val radius = CornerRadius(10.dp.toPx())

        // ── Qoraytirilgan fon (oynacha kesib olinadi) ──────────────────
        val outerPath = Path().apply { addRect(Rect(Offset.Zero, size)) }
        val innerPath = Path().apply { addRoundRect(RoundRect(rect, radius)) }
        val dimPath = Path().apply { op(outerPath, innerPath, PathOperation.Difference) }
        drawPath(dimPath, Color.Black.copy(alpha = 0.68f))

        // ── Oynacha chegarasi ──────────────────────────────────────────
        drawRoundRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(left, top),
            size = ComposeSize(cardW, cardH),
            cornerRadius = radius,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8.dp.toPx())
        )

        // ── Burchak aksentlari (yashil) ───────────────────────────────
        val al = 26.dp.toPx()   // aksent uzunligi
        val aw = 3.5.dp.toPx()  // aksent qalinligi
        val accent = Color(0xFF66BB6A)

        // Yuqori-chap
        drawLine(accent, Offset(left, top + al), Offset(left, top), aw, StrokeCap.Round)
        drawLine(accent, Offset(left, top), Offset(left + al, top), aw, StrokeCap.Round)
        // Yuqori-o'ng
        drawLine(accent, Offset(right - al, top), Offset(right, top), aw, StrokeCap.Round)
        drawLine(accent, Offset(right, top), Offset(right, top + al), aw, StrokeCap.Round)
        // Pastki-chap
        drawLine(accent, Offset(left, bottom - al), Offset(left, bottom), aw, StrokeCap.Round)
        drawLine(accent, Offset(left, bottom), Offset(left + al, bottom), aw, StrokeCap.Round)
        // Pastki-o'ng
        drawLine(accent, Offset(right - al, bottom), Offset(right, bottom), aw, StrokeCap.Round)
        drawLine(accent, Offset(right, bottom - al), Offset(right, bottom), aw, StrokeCap.Round)

        // ── Animatsiyali skanerlash chizig'i ──────────────────────────
        val scanY = top + cardH * scanLineY
        val scanPath = Path().apply { addRoundRect(RoundRect(rect, radius)) }
        clipPath(scanPath, clipOp = ClipOp.Intersect) {
            drawLine(
                color = Color(0xFF66BB6A).copy(alpha = 0.75f),
                start = Offset(left + 12.dp.toPx(), scanY),
                end = Offset(right - 12.dp.toPx(), scanY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // ── MRZ zona belgisi (pastki 22%) ─────────────────────────────
        val mrzTop = bottom - cardH * 0.22f
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(left + 6.dp.toPx(), mrzTop),
            end = Offset(right - 6.dp.toPx(), mrzTop),
            strokeWidth = 1.dp.toPx()
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  Yo'riqnoma banneri
// ═══════════════════════════════════════════════════════════════════════════

enum class ScanHint {
    ALIGN_CARD,    // ID kartani to'g'rilang
    HOLD_STILL,    // Ushlab turing
    TOO_FAR,       // Yaqinroq keling
    TOO_DARK,      // Yorug'lik yetarli emas
    PROCESSING,    // Yuqori sifatli rasm va yuz aniqlanmoqda
    SUCCESS,       // Topildi!
}



@Composable
private fun ScanHintBanner(hint: ScanHint) {
    val (text, color) = when (hint) {
        ScanHint.ALIGN_CARD -> Pair(
            stringResource(R.string.scan_hint_align_card),
            Color.Black.copy(alpha = 0.72f)
        )
        ScanHint.HOLD_STILL -> Pair(
            stringResource(R.string.scan_hint_hold_still),
            Color(0xFF1565C0).copy(alpha = 0.88f)
        )
        ScanHint.TOO_FAR -> Pair(
            stringResource(R.string.scan_hint_too_far),
            Color(0xFFE65100).copy(alpha = 0.88f)
        )
        ScanHint.TOO_DARK -> Pair(
            stringResource(R.string.scan_hint_too_dark),
            Color(0xFF6A1B9A).copy(alpha = 0.88f)
        )
        ScanHint.PROCESSING -> Pair(
            stringResource(R.string.scan_hint_processing),
            Color(0xFF0277BD).copy(alpha = 0.9f)
        )
        ScanHint.SUCCESS -> Pair(
            stringResource(R.string.scan_hint_success),
            Color(0xFF1B5E20).copy(alpha = 0.95f)
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = color
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  Barqarorlik kuzatuvchi
// ═══════════════════════════════════════════════════════════════════════════

private class ScanStabilityTracker {
    private var lastKey: String? = null
    private var hits: Int = 0
    private var lastAnalysisAt: Long = 0L

    val currentHits: Int get() = hits

    fun cooldownPassed(now: Long): Boolean {
        if (now - lastAnalysisAt < ANALYSIS_COOLDOWN_MS) return false
        lastAnalysisAt = now
        return true
    }

    fun registerCandidate(key: String): Boolean {
        if (key == lastKey) hits++ else {
            lastKey = key; hits = 1
        }
        return hits >= MIN_CONFIDENCE_HITS
    }

    fun reset() {
        lastKey = null; hits = 0
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  Kadr tahlili
// ═══════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalGetImage::class)
private fun analyzeIdCardFrame(
    imageProxy: ImageProxy,
    recognizer: TextRecognizer,
    resultAlreadyDelivered: Boolean,
    scanState: ScanStabilityTracker,
    onProgressUpdate: (Float) -> Unit,
    onHintChange: (ScanHint) -> Unit,
    onConfirmed: (ParsedIdCardData) -> Unit,
) {
    val now = System.currentTimeMillis()
    if (resultAlreadyDelivered || !scanState.cooldownPassed(now)) {
        imageProxy.close()
        return
    }

    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close(); return
    }

    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

    recognizer.process(inputImage)
        .addOnSuccessListener { visionText ->
            val raw = visionText.text

            // Kam matn → kamera juda uzoqda yoki qorong'i
            when {
                raw.length < 30 -> {
                    onHintChange(ScanHint.TOO_FAR)
                    return@addOnSuccessListener
                }

                raw.lines().all { it.isBlank() } -> {
                    onHintChange(ScanHint.TOO_DARK)
                    return@addOnSuccessListener
                }
            }

            val parsed = IdCardParser.parse(raw)

            when {
                parsed.isReliable -> {
                    // Karta raqami + boshqa ma'lumotlar topildi
                    val key = parsed.cardNumber.ifBlank {
                        // Karta raqami yo'q bo'lsa familiya + sana bilan kalit
                        "${parsed.surname}${parsed.birthDateMillis}"
                    }
                    val confirmed = scanState.registerCandidate(key)

                    // Progress (0.0 → 1.0)
                    val progress = scanState.currentHits.toFloat() / MIN_CONFIDENCE_HITS
                    onProgressUpdate(progress.coerceIn(0f, 1f))
                    onHintChange(ScanHint.HOLD_STILL)

                    if (confirmed) onConfirmed(parsed)
                }

                parsed.cardNumber.isNotBlank() -> {
                    // Faqat raqam topildi — davom etish
                    onHintChange(ScanHint.HOLD_STILL)
                }

                raw.length > 100 -> {
                    // Ko'p matn bor lekin format mos emas — to'g'rilang
                    onHintChange(ScanHint.ALIGN_CARD)
                }

                else -> {
                    onHintChange(ScanHint.TOO_FAR)
                }
            }
        }
        .addOnFailureListener { onHintChange(ScanHint.ALIGN_CARD) }
        .addOnCompleteListener { imageProxy.close() }
}

// ═══════════════════════════════════════════════════════════════════════════
//  Kamera yordamchi funksiyalar
// ═══════════════════════════════════════════════════════════════════════════

private fun Camera.triggerAutofocus(previewView: PreviewView) {
    try {
        val factory = previewView.meteringPointFactory
        val point = factory.createPoint(0.5f, 0.5f)
        val action = FocusMeteringAction.Builder(point)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        cameraControl.startFocusAndMetering(action)
    } catch (e: Exception) {
        // Fokus xatosi — davom etish
    }
}