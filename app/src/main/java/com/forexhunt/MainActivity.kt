package com.forexhunt

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import coil.compose.AsyncImage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ForexHuntApp() }
    }
}

@Composable
private fun ForexHuntApp() {
    val context = LocalContext.current
    val selectedImage = remember { mutableStateOf<Uri?>(null) }
    val inspectionText = remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> selectedImage.value = uri; inspectionText.value = null }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF080D16)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(30.dp))
                Text(
                    text = "FOREXHUNT",
                    color = Color(0xFF63D8FF),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Price Action Chart Study",
                    color = Color(0xFF9BAFC4),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(30.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111C2B))
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            text = "تصویر نمودار را انتخاب کن",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "از TradingView یا MetaTrader اسکرین‌شات بگیر و از گالری وارد کن.",
                            color = Color(0xFFB5C4D4),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(18.dp))

                        if (selectedImage.value == null) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(220.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0A1421)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    androidx.compose.material3.Icon(
                                        imageVector = Icons.Default.ImageSearch,
                                        contentDescription = null,
                                        tint = Color(0xFF63D8FF),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text("هنوز تصویری انتخاب نشده", color = Color(0xFF8FA5BB))
                                }
                            }
                        } else {
                            AsyncImage(
                                model = selectedImage.value,
                                contentDescription = "Selected chart screenshot",
                                modifier = Modifier.fillMaxWidth().height(260.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            androidx.compose.material3.Icon(
                                Icons.Default.AddPhotoAlternate,
                                contentDescription = null
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(if (selectedImage.value == null) "انتخاب تصویر نمودار" else "تغییر تصویر")
                        }
                        if (selectedImage.value != null) {
                            Button(
                                onClick = {
                                    val uri = selectedImage.value
                                    if (uri != null) {
                                        inspectionText.value = "در حال بررسی تصویر..."
                                        scope.launch {
                                            val inspection = withContext(Dispatchers.IO) {
                                                runCatching {
                                                    context.contentResolver.openInputStream(uri)?.use { stream ->
                                                        val bitmap = BitmapFactory.decodeStream(stream) ?: return@use null
                                                        try {
                                                            val imageStats = ChartImageAnalyzer.inspect(bitmap)
                                                            val detectedRegion = ChartRegionDetector.detect(bitmap)
                                                            val candleMarks = CandleCandidateDetector.detect(bitmap, detectedRegion)
                                                            val chartWidth = detectedRegion?.width ?: bitmap.width
                                                            val chartHeight = detectedRegion?.height ?: bitmap.height
                                                            val study = ChartStudyEngine.analyze(candleMarks, chartWidth, chartHeight)
                                                            Triple(imageStats, detectedRegion, Pair(candleMarks.size, study))
                                                        } finally {
                                                            bitmap.recycle()
                                                        }
                                                    }
                                                }.getOrNull()
                                            }
                                            inspectionText.value = if (inspection == null) {
                                                "خواندن تصویر ناموفق بود. یک تصویر واضح‌تر انتخاب کن."
                                            } else {
                                                val (stats, region, detected) = inspection
                                                val (candidateCount, study) = detected
                                                val pivotText = if (study.observations.isEmpty()) {
                                                    "نقطه چرخش قابل اتکایی پیدا نشد؛ تصویر یا تشخیص کندل‌ها نیاز به اصلاح دارد.\n"
                                                } else {
                                                    "مشاهدات ساختاری احتمالی:\n" + study.observations.joinToString("\n") {
                                                        "• ${it.kind} در مختصات تصویر (x=${it.x}, y=${it.y})"
                                                    } + "\n"
                                                }
                                                "ابعاد تصویر: ${stats.width} × ${stats.height} پیکسل\n" +
                                                    "ستون‌های رنگی احتمالی: ${stats.candidateColumns}\n" +
                                                    "تراکم پیکسل‌های رنگی: ${stats.coloredPixelRatio}%\n" +
                                                    (region?.let {
                                                        "محدوده فعال تقریبی: چپ ${it.left}، بالا ${it.top}، راست ${it.right}، پایین ${it.bottom}\n"
                                                    } ?: "محدوده نمودار به‌طور مطمئن پیدا نشد.\n") +
                                                    "نامزدهای کندل‌مانند: $candidateCount\n" +
                                                    "خوشه‌های سقف/کف تصویری احتمالی: ${study.possibleUpperZones}/${study.possibleLowerZones}\n" +
                                                    pivotText +
                                                    "مختصات تصویری‌اند، نه قیمت؛ این تحلیل آزمایشی است و باید دستی بازبینی شود."
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("بررسی اولیه تصویر (آفلاین)") }
                            inspectionText.value?.let { message ->
                                Spacer(Modifier.height(8.dp))
                                Text(message, color = Color(0xFF9EDCF4), style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(
                                onClick = { selectedImage.value = null; inspectionText.value = null },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("حذف تصویر") }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101A27))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("مرحله بعد", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "تشخیص محدوده نمودار، کندل‌ها و ساختار بازار به‌صورت آفلاین؛ فعلاً در حال توسعه.",
                            color = Color(0xFF9FB0C2),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "ابزار آموزشی و شبیه‌سازی — بدون اتصال به بروکر یا اجرای سفارش",
                    color = Color(0xFF71869B),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
