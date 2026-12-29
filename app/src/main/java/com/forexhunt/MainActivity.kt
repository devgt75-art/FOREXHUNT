package com.forexhunt

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ForexHuntApp() }
    }
}

private data class ChartAnalysisResult(
    val imageWidth: Int,
    val imageHeight: Int,
    val stats: ChartImageStats,
    val region: ChartRegion?,
    val candidateCount: Int,
    val study: ChartStudy
)

@Composable
private fun ForexHuntApp() {
    val context = LocalContext.current
    val selectedImage = remember { mutableStateOf<Uri?>(null) }
    val analysis = remember { mutableStateOf<ChartAnalysisResult?>(null) }
    val status = remember { mutableStateOf<String?>(null) }
    val busy = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            selectedImage.value = uri
            analysis.value = null
            status.value = null
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF080D16)) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(18.dp))
                Text("FOREXHUNT", color = Color(0xFF63D8FF), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                Text("OFFLINE PRICE ACTION STUDY", color = Color(0xFF9BAFC4), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(22.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111C2B))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("۱. تصویر نمودار", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "اسکرین‌شات ذخیره‌شده از TradingView یا MetaTrader را مستقیماً از گالری انتخاب کن.",
                            color = Color(0xFFB5C4D4), style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(14.dp))
                        if (selectedImage.value == null) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF0A1421)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    androidx.compose.material3.Icon(Icons.Default.ImageSearch, null, tint = Color(0xFF63D8FF), modifier = Modifier.size(44.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("تصویری انتخاب نشده", color = Color(0xFF8FA5BB))
                                }
                            }
                        } else {
                            val uri = selectedImage.value
                            Box(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF050A11)),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "تصویر نمودار انتخاب‌شده",
                                    modifier = Modifier.fillMaxWidth().height(260.dp),
                                    contentScale = ContentScale.Fit
                                )
                                analysis.value?.let { result ->
                                    ChartOverlay(
                                        imageWidth = result.imageWidth,
                                        imageHeight = result.imageHeight,
                                        region = result.region,
                                        observations = result.study.observations,
                                        modifier = Modifier.fillMaxWidth().height(260.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) {
                            androidx.compose.material3.Icon(Icons.Default.AddPhotoAlternate, null)
                            Spacer(Modifier.size(8.dp))
                            Text(if (selectedImage.value == null) "انتخاب تصویر از گالری" else "انتخاب تصویر دیگر")
                        }
                        if (selectedImage.value != null) {
                            Button(
                                enabled = !busy.value,
                                onClick = {
                                    val uri = selectedImage.value ?: return@Button
                                    busy.value = true
                                    status.value = "در حال تحلیل آفلاین تصویر..."
                                    analysis.value = null
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            runCatching { analyzeImage(contextUri = uri, resolver = context.contentResolver) }.getOrNull()
                                        }
                                        analysis.value = result
                                        status.value = if (result == null) {
                                            "خواندن تصویر ناموفق بود. فرمت یا وضوح تصویر را بررسی و دوباره انتخاب کن."
                                        } else {
                                            "تحلیل تمام شد. علامت‌های روی عکس، تشخیص‌های آزمایشی‌اند و باید با چشم بررسی شوند."
                                        }
                                        busy.value = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (busy.value) "در حال بررسی..." else "۲. تحلیل تصویر به‌صورت آفلاین") }
                            OutlinedButton(
                                onClick = { selectedImage.value = null; analysis.value = null; status.value = null },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("حذف تصویر") }
                        }
                        status.value?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = Color(0xFF9EDCF4), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                analysis.value?.let { result ->
                    Spacer(Modifier.height(14.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF111C2B)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("۳. گزارش بررسی تصویر", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            MetricRow("ابعاد نسخه پردازش‌شده", "${result.imageWidth} × ${result.imageHeight}")
                            MetricRow("ستون‌های رنگی احتمالی", result.stats.candidateColumns.toString())
                            MetricRow("تراکم رنگی", "${result.stats.coloredPixelRatio}%")
                            MetricRow("نامزدهای کندل‌مانند", result.candidateCount.toString())
                            MetricRow("خوشه‌های تصویری سقف / کف", "${result.study.possibleUpperZones} / ${result.study.possibleLowerZones}")
                            result.region?.let {
                                Spacer(Modifier.height(8.dp))
                                Text("محدوده فعال تقریبی تصویر: ${it.width} × ${it.height} پیکسل (اطمینان الگوریتم: ${it.confidencePercent}٪)", color = Color(0xFFB5C4D4), style = MaterialTheme.typography.bodySmall)
                            } ?: Text("محدوده نمودار به‌طور مطمئن جدا نشد.", color = Color(0xFFFFC078), style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(12.dp))
                            Text("نقاط چرخش تصویری احتمالی", color = Color(0xFF63D8FF), fontWeight = FontWeight.Bold)
                            if (result.study.observations.isEmpty()) {
                                Text("نقطه مشخصی شناسایی نشد. ممکن است تصویر شلوغ، کم‌وضوح یا دارای رنگ‌بندی متفاوت باشد.", color = Color(0xFFB5C4D4), style = MaterialTheme.typography.bodySmall)
                            } else {
                                result.study.observations.forEach { point ->
                                    Text("• ${point.kind} — x=${point.x} ، y=${point.y}", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    Text(point.explanation, color = Color(0xFF9BAFC4), style = MaterialTheme.typography.bodySmall)
                                    Spacer(Modifier.height(5.dp))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "توجه: این‌ها مختصات پیکسلی هستند، نه قیمت بازار. خطوط شبکه، اندیکاتورها و ابزارهای رسم ممکن است با کندل اشتباه شوند.",
                                color = Color(0xFFFFC078), style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF101A27))) {
                    Column(Modifier.padding(14.dp)) {
                        Text("حریم خصوصی و محدودیت‌ها", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "پردازش تصویر روی گوشی انجام می‌شود. برنامه به حساب معاملاتی یا بروکر وصل نمی‌شود و سفارشی اجرا نمی‌کند. نسخه فعلی قیمت محور، تایم‌فریم یا داده OHLC را از عکس استخراج نمی‌کند.",
                            color = Color(0xFF9FB0C2), style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("FOREXHUNT • ابزار آموزشی آفلاین", color = Color(0xFF71869B), style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFFB5C4D4), style = MaterialTheme.typography.bodySmall)
        Text(value, color = Color.White, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ChartOverlay(
    imageWidth: Int,
    imageHeight: Int,
    region: ChartRegion?,
    observations: List<ChartObservation>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (imageWidth <= 0 || imageHeight <= 0) return@Canvas
        val scale = min(size.width / imageWidth, size.height / imageHeight)
        val drawnWidth = imageWidth * scale
        val drawnHeight = imageHeight * scale
        val offsetX = (size.width - drawnWidth) / 2f
        val offsetY = (size.height - drawnHeight) / 2f
        region?.let {
            drawRect(
                color = Color(0xFF63D8FF),
                topLeft = Offset(offsetX + it.left * scale, offsetY + it.top * scale),
                size = Size(it.width * scale, it.height * scale),
                style = Stroke(width = 2.dp.toPx())
            )
        }
        observations.forEach { point ->
            val color = if (point.kind == "سقف احتمالی") Color(0xFFFFB45C) else Color(0xFF63E6A4)
            drawCircle(color, radius = 6.dp.toPx(), center = Offset(offsetX + point.x * scale, offsetY + point.y * scale))
            drawCircle(Color(0xFF07111D), radius = 2.dp.toPx(), center = Offset(offsetX + point.x * scale, offsetY + point.y * scale))
        }
    }
}

private fun analyzeImage(
    contextUri: Uri,
    resolver: android.content.ContentResolver
): ChartAnalysisResult {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(contextUri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        ?: error("Unable to read image bounds")
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid image" }

    val sample = max(1, max(bounds.outWidth, bounds.outHeight) / 1400)
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(contextUri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: error("Unable to decode image")
    val bitmap = if (max(decoded.width, decoded.height) > 1400) {
        val scale = 1400f / max(decoded.width, decoded.height)
        Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt().coerceAtLeast(1), (decoded.height * scale).toInt().coerceAtLeast(1), true).also {
            if (it !== decoded) decoded.recycle()
        }
    } else decoded

    try {
        val stats = ChartImageAnalyzer.inspect(bitmap)
        val region = ChartRegionDetector.detect(bitmap)
        val marks = CandleCandidateDetector.detect(bitmap, region)
        val study = ChartStudyEngine.analyze(marks, region?.width ?: bitmap.width, region?.height ?: bitmap.height)
        return ChartAnalysisResult(bitmap.width, bitmap.height, stats, region, marks.size, study)
    } finally {
        bitmap.recycle()
    }
}
