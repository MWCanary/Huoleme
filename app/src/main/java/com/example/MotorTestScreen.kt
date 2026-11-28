package com.example

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

// SHA-256 hash of motor test password (no plaintext stored)
private const val MOTOR_TEST_PASSWORD_HASH =
    "d619e89bdaae0de8760ea721fa1ba8d9a819870b1ba82d720e7ac802270fce92"

private enum class MotorLoopPreset(
    val title: String,
    val desc: String,
    val onMs: Long,
    val offMs: Long,
    val amplitude: Int
) {
    PULSE("短促脉冲循环", "120ms 振动 / 180ms 间隔，测试马达启停响应与清脆度", 120L, 180L, 255),
    STANDARD("标准节奏循环", "300ms 振动 / 300ms 间隔，均衡测试线性/转子马达稳定性", 300L, 300L, 220),
    CONTINUOUS("持续强力循环", "连续不间断循环振动，测试马达满载输出", 600L, 0L, 255),
    CUSTOM("自定义循环参数", "手动调节单次振动时长、间隔时长与振动强度", 200L, 200L, 255)
}

@Composable
fun MotorTestPasswordDialog(
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    fun verify() {
        if (hashSha256(password) == MOTOR_TEST_PASSWORD_HASH) {
            isError = false
            onUnlocked()
        } else {
            isError = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("马达测试验证", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "请输入密码以进入马达循环振动测试页面",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        isError = false
                    },
                    label = { Text("请输入密码") },
                    singleLine = true,
                    isError = isError,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { verify() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("motor_test_password_input")
                )
                if (isError) {
                    Text(
                        text = "密码错误，请重试",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { verify() },
                modifier = Modifier.testTag("motor_test_password_confirm")
            ) {
                Text("解锁")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
fun MotorTestSubPage(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val hasVibrator = remember { VibrationHelper.hasVibrator(context) }
    val hasAmplitudeControl = remember { VibrationHelper.hasAmplitudeControl(context) }

    var selectedPreset by remember { mutableStateOf(MotorLoopPreset.PULSE) }
    var customOnMs by remember { mutableFloatStateOf(200f) }
    var customOffMs by remember { mutableFloatStateOf(200f) }
    var customAmplitude by remember { mutableFloatStateOf(255f) }
    var isTesting by remember { mutableStateOf(false) }

    val activeOnMs = if (selectedPreset == MotorLoopPreset.CUSTOM) customOnMs.roundToInt().toLong() else selectedPreset.onMs
    val activeOffMs = if (selectedPreset == MotorLoopPreset.CUSTOM) customOffMs.roundToInt().toLong() else selectedPreset.offMs
    val activeAmplitude = if (selectedPreset == MotorLoopPreset.CUSTOM) customAmplitude.roundToInt() else selectedPreset.amplitude

    fun applyVibrationState(running: Boolean) {
        if (running && hasVibrator) {
            VibrationHelper.startMotorLoopTest(
                context = context,
                onDurationMs = activeOnMs,
                offDurationMs = activeOffMs,
                amplitude = activeAmplitude
            )
        } else {
            VibrationHelper.stopVibration(context)
        }
    }

    BackHandler {
        isTesting = false
        VibrationHelper.stopVibration(context)
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            VibrationHelper.stopVibration(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    isTesting = false
                    VibrationHelper.stopVibration(context)
                    onBack()
                },
                modifier = Modifier.testTag("motor_test_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "马达测试实验室",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Hardware Status Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (hasVibrator) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = if (hasVibrator) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasVibrator) "设备马达硬件就绪" else "未检测到可用振动马达",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (hasAmplitudeControl) {
                        "振幅调节支持：支持（256 级细腻强度调节）"
                    } else {
                        "振幅调节支持：不支持（将按设备默认强度执行循环振动）"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Loop Pattern Selection Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "循环振动测试模式",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                MotorLoopPreset.entries.forEach { preset ->
                    val isSelected = selectedPreset == preset
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedPreset = preset
                                if (isTesting) {
                                    VibrationHelper.startMotorLoopTest(
                                        context = context,
                                        onDurationMs = if (preset == MotorLoopPreset.CUSTOM) customOnMs.roundToInt().toLong() else preset.onMs,
                                        offDurationMs = if (preset == MotorLoopPreset.CUSTOM) customOffMs.roundToInt().toLong() else preset.offMs,
                                        amplitude = if (preset == MotorLoopPreset.CUSTOM) customAmplitude.roundToInt() else preset.amplitude
                                    )
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = preset.desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (selectedPreset == MotorLoopPreset.CUSTOM) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "单次振动时长：${customOnMs.roundToInt()} ms",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = customOnMs,
                            onValueChange = { customOnMs = it },
                            onValueChangeFinished = {
                                if (isTesting) applyVibrationState(true)
                            },
                            valueRange = 50f..1000f
                        )

                        Text(
                            text = "间隔停顿时长：${customOffMs.roundToInt()} ms（0 为持续振动）",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = customOffMs,
                            onValueChange = { customOffMs = it },
                            onValueChangeFinished = {
                                if (isTesting) applyVibrationState(true)
                            },
                            valueRange = 0f..1000f
                        )

                        if (hasAmplitudeControl) {
                            Text(
                                text = "振动强度：${customAmplitude.roundToInt()} / 255",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Slider(
                                value = customAmplitude,
                                onValueChange = { customAmplitude = it },
                                onValueChangeFinished = {
                                    if (isTesting) applyVibrationState(true)
                                },
                                valueRange = 30f..255f
                            )
                        }
                    }
                }
            }
        }

        // Control Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.elevatedCardColors(
                containerColor = if (isTesting) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isTesting) {
                        "🟢 循环振动测试进行中（${activeOnMs}ms 振 / ${activeOffMs}ms 停）"
                    } else {
                        "⚪ 马达测试已停止"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isTesting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        val next = !isTesting
                        isTesting = next
                        applyVibrationState(next)
                    },
                    enabled = hasVibrator,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTesting) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("motor_test_toggle_button")
                ) {
                    Text(
                        text = if (isTesting) "停止循环振动测试" else "开始循环振动测试",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}
