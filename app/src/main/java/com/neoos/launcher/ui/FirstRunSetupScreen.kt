package com.neoos.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FirstRunSetupScreen(
    isDefaultLauncher: Boolean,
    onOpenSettings: () -> Unit,
    onChooseDefaultLauncher: () -> Unit,
    onComplete: () -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val totalSteps = 3

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF4F6FA)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFEAF0FA), Color(0xFFF7F8FC), Color(0xFFE9EDF5))
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(totalSteps) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .background(
                                    if (index <= step) Color(0xFF526B9B) else Color(0xFFD4DAE5),
                                    CircleShape
                                )
                        )
                    }
                }

                Spacer(Modifier.height(36.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "setup-step"
                ) { page ->
                    when (page) {
                        0 -> SetupPage(
                            icon = { Icon(Icons.Default.Home, null, tint = Color(0xFF526B9B), modifier = Modifier.size(34.dp)) },
                            eyebrow = "NEOOS • НАСТРОЙКА",
                            title = "Твой новый\nдом начинается здесь",
                            description = "Подготовим главный экран, чтобы NeoOS стала удобной частью твоего Android. Настройки можно будет изменить в любой момент.",
                            detailTitle = "Знакомый Android. Новый характер.",
                            detail = "Чистый рабочий стол, быстрый поиск, виджеты и привычное управление."
                        )
                        1 -> SetupPage(
                            icon = { Icon(Icons.Default.Palette, null, tint = Color(0xFF526B9B), modifier = Modifier.size(34.dp)) },
                            eyebrow = "ШАГ 1 ИЗ 2",
                            title = "Настрой внешний вид",
                            description = "Выбери обои, светлую или тёмную тему, размер значков и сетку рабочего стола.",
                            detailTitle = "Всё под твоим контролем",
                            detail = "Открой настройки персонализации сейчас или оставь стандартный вариант и продолжи."
                        )
                        else -> SetupPage(
                            icon = { Icon(Icons.Default.Check, null, tint = Color(0xFF526B9B), modifier = Modifier.size(34.dp)) },
                            eyebrow = "ПОСЛЕДНИЙ ШАГ",
                            title = if (isDefaultLauncher) "NeoOS уже дома" else "Сделаем NeoOS главным экраном",
                            description = if (isDefaultLauncher) {
                                "NeoOS уже выбрана приложением главного экрана. Можно начинать."
                            } else {
                                "Выбери NeoOS в системном окне Android, чтобы кнопка «Домой» открывала этот рабочий стол."
                            },
                            detailTitle = "Это безопасно и обратимо",
                            detail = "Выбор выполняется самим Android. В любой момент можно вернуть другой лаунчер в системных настройках."
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                when (step) {
                    1 -> {
                        Button(
                            onClick = onOpenSettings,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) { Text("Настроить внешний вид") }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { step = 2 },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) { Text("Оставить стандартный вид") }
                    }
                    2 -> {
                        if (!isDefaultLauncher) {
                            Button(
                                onClick = onChooseDefaultLauncher,
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(18.dp)
                            ) { Text("Выбрать NeoOS") }
                            Spacer(Modifier.height(10.dp))
                        }
                        Button(
                            onClick = onComplete,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) { Text("Начать пользоваться NeoOS") }
                    }
                    else -> {
                        Button(
                            onClick = { step = 1 },
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) { Text("Начать настройку") }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onComplete,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) { Text("Пропустить") }
                    }
                }

                if (step > 0) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { step = (step - 1).coerceAtLeast(0) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) { Text("Назад") }
                }
            }
        }
    }
}

@Composable
private fun SetupPage(
    icon: @Composable () -> Unit,
    eyebrow: String,
    title: String,
    description: String,
    detailTitle: String,
    detail: String
) {
    Column {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.82f),
            shadowElevation = 1.dp
        ) {
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) { icon() }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            text = eyebrow,
            color = Color(0xFF526B9B),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            color = Color(0xFF172235),
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = description,
            color = Color(0xFF596579),
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
        Spacer(Modifier.height(24.dp))
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.84f))
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(detailTitle, color = Color(0xFF26364F), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text(detail, color = Color(0xFF657187), fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
    }
}
