package me.dizzykitty3.androidtoolkitty.home

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.json.Json
import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.datastore.LocalSettingsViewModel
import me.dizzykitty3.androidtoolkitty.datastore.WheelOfFortuneItems
import me.dizzykitty3.androidtoolkitty.ui.home.WheelOfFortuneActivity
import me.dizzykitty3.androidtoolkitty.uicomponents.BaseCard
import me.dizzykitty3.androidtoolkitty.uicomponents.SpacerPadding
import me.dizzykitty3.androidtoolkitty.utils.IntentUtils.openScreen
import me.dizzykitty3.androidtoolkitty.utils.SnackbarUtils.showSnackbar
import timber.log.Timber
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val DEFAULT_WHEEL_ITEM_COUNT = 4
private const val WHEEL_TEXT_SIZE = 40f
private const val WHEEL_SIZE_DP = 250
private const val SPIN_BASE_ROTATIONS = 3
private const val ARROW_BASE_OFFSET = 15f
private const val ARROW_POINT_OFFSET = 30f
private const val ARROW_HALF_WIDTH = 10f
private const val WHEEL_OUTLINE_WIDTH = 4f
private const val MAX_EDITABLE_LIST_HEIGHT_DP = 200

@Composable
fun WheelOfFortune() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    BaseCard(
        title = R.string.wheel_of_fortune,
        icon = Icons.Outlined.Casino,
        hasShowMore = true,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            context.openScreen(WheelOfFortuneActivity::class.java)
        }) {
        WheelOfFortuneContent()
    }
}

@Composable
fun WheelOfFortuneContent(withEditableList: Boolean = false) {
    val viewModel = LocalSettingsViewModel.current
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val item = stringResource(R.string.item)

    val items = remember(settingsState.wheelOfFortuneItems, item) {
        decodeWheelItems(settingsState.wheelOfFortuneItems, item)
    }

    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val paint = remember(textColor) {
        Paint().apply {
            color = textColor
            textAlign = Paint.Align.CENTER
            textSize = WHEEL_TEXT_SIZE
        }
    }
    var hasRotated by remember { mutableStateOf(false) }
    var isSpinning by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val colors = List(2) { index ->
        when (index) {
            0 -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surface
        }
    }
    var targetRotationDegrees by remember { mutableFloatStateOf(0f) }
    val currentRotationDegrees by animateFloatAsState(
        targetValue = targetRotationDegrees,
        animationSpec = tween(durationMillis = 3000, easing = FastOutSlowInEasing), label = "",
    )
    val view = LocalView.current
    var selected by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentRotationDegrees) {
        if (currentRotationDegrees == targetRotationDegrees && hasRotated) {
            isSpinning = false
            val selectedIndex = selectedWheelItemIndex(
                rotationDegrees = targetRotationDegrees,
                itemCount = items.size,
            )
            val result = items[selectedIndex]
            selected = result

            view.showSnackbar(result)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val primary = MaterialTheme.colorScheme.primary

        if (withEditableList) {
            ExpandableList(
                items = items,
                onItemsChange = { updatedItems ->
                    val itemsJson = Json.encodeToString(WheelOfFortuneItems(updatedItems))
                    viewModel.updateWheelOfFortuneItems(itemsJson)
                },
                expanded = expanded,
                setExpanded = { value -> expanded = value },
                isSpinning = isSpinning
            )
            SpacerPadding()
            SpacerPadding()
            SpacerPadding()
        }

        Canvas(
            modifier = Modifier
                .size(WHEEL_SIZE_DP.dp)
                .aspectRatio(1F)
        ) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.minDimension / 2
            items.indices.forEach { index ->
                val startAngle = (360f / items.size * index + currentRotationDegrees) % 360
                val sweepAngle = 360f / items.size
                val color = colors[index % colors.size]
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = true,
                    size = Size(radius * 2, radius * 2),
                    topLeft = Offset(center.x - radius, center.y - radius)
                )
                val endAngleRad = Math.toRadians((startAngle + sweepAngle).toDouble()).toFloat()
                val lineEnd = Offset(
                    center.x + radius * cos(endAngleRad), center.y + radius * sin(endAngleRad)
                )
                drawLine(
                    color = Color.Black, start = center, end = lineEnd, strokeWidth = 2f
                )
            }
            items.forEachIndexed { index, item ->
                val textAngleRad =
                    Math.toRadians((360f / items.size * index + currentRotationDegrees + 360f / items.size / 2) % 360.toDouble())
                        .toFloat()
                val textRadius = radius * 0.7F
                drawContext.canvas.nativeCanvas.drawText(
                    item,
                    center.x + textRadius * cos(textAngleRad),
                    center.y + textRadius * sin(textAngleRad),
                    paint
                )
            }
            val arrowPath = Path().apply {
                moveTo(center.x, center.y - radius - ARROW_BASE_OFFSET)
                lineTo(center.x - ARROW_HALF_WIDTH, center.y - radius - ARROW_POINT_OFFSET)
                lineTo(center.x + ARROW_HALF_WIDTH, center.y - radius - ARROW_POINT_OFFSET)
                close()
            }
            drawPath(arrowPath, primary)
            drawCircle(
                color = Color.Black,
                radius = radius,
                center = center,
                style = Stroke(width = WHEEL_OUTLINE_WIDTH)
            )
        }

        SpacerPadding()

        val haptic = LocalHapticFeedback.current

        FilledTonalButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (items.isNotEmpty() && !isSpinning) {
                    if (expanded) {
                        expanded = false
                    }
                    isSpinning = true
                    hasRotated = true
                    val randomBaseCircles = SPIN_BASE_ROTATIONS
                    val fineTunedAngle = Random.nextInt(360)
                    targetRotationDegrees += (360 * randomBaseCircles) + fineTunedAngle
                }
            }) {
            Text(text = stringResource(R.string.start))
        }

        SpacerPadding()

        Column(Modifier.horizontalScroll(rememberScrollState())) {
            Text(
                "${stringResource(R.string.result)} ${selected ?: stringResource(R.string.unknown)}"
            )
        }
    }
}

internal fun selectedWheelItemIndex(rotationDegrees: Float, itemCount: Int): Int {
    if (itemCount <= 0) return 0

    val normalizedRotationDegrees = rotationDegrees % 360
    val anglePerItem = 360f / itemCount
    return (((360 - normalizedRotationDegrees + 270) % 360) / anglePerItem).toInt() % itemCount
}

internal fun decodeWheelItems(itemsJson: String?, itemLabel: String): List<String> {
    val defaultItems = List(DEFAULT_WHEEL_ITEM_COUNT) { index -> "$itemLabel ${index + 1}" }
    if (itemsJson.isNullOrEmpty()) return defaultItems

    return try {
        Json.decodeFromString<WheelOfFortuneItems>(itemsJson).items
            .takeIf { it.isNotEmpty() }
            ?: defaultItems
    } catch (e: Exception) {
        Timber.e(e)
        defaultItems
    }
}

@Composable
private fun ExpandableList(
    items: List<String>,
    onItemsChange: (List<String>) -> Unit,
    expanded: Boolean,
    setExpanded: (Boolean) -> Unit,
    isSpinning: Boolean
) {
    var editingIndex by remember { mutableIntStateOf(-1) }
    val editingText =
        remember { mutableStateListOf<String>().also { list -> items.forEach { list.add(it) } } }
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(items) {
        editingText.clear()
        editingText.addAll(items)
    }

    LaunchedEffect(editingIndex, items.size) {
        if (editingIndex >= 0) {
            listState.animateScrollToItem(index = editingIndex)
            keyboardController?.show()
        }
    }

    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isSpinning) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    setExpanded(!expanded)
                }
                .padding(8.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(8.dp)) {
            Text(
                text = items.joinToString(", "),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1F)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ArrowDropDown else Icons.AutoMirrored.Filled.ArrowRight,
                contentDescription = stringResource(R.string.expand),
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            val item = stringResource(R.string.item)
            Column {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.heightIn(max = MAX_EDITABLE_LIST_HEIGHT_DP.dp)
                ) {
                    itemsIndexed(items) { index, item ->
                        val editing = editingIndex == index
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .then(
                                    if (editing) Modifier
                                    else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                .padding(8.dp)
                        ) {
                            if (editing) {
                                TextField(
                                    shape = TextFieldDefaults.roundedShape,
                                    colors = TextFieldDefaults.tonalColors(),
                                    value = editingText[index],
                                    onValueChange = { editingText[index] = it },
                                    modifier = Modifier.weight(1F),
                                    singleLine = true
                                )
                                IconButton(onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val updatedList = items.toMutableList()
                                        .also { it[index] = editingText[index] }
                                    onItemsChange(updatedList)
                                    editingIndex = -1
                                }) {
                                    Icon(Icons.Default.Check, contentDescription = stringResource(R.string.done))
                                }
                            } else {
                                Text(
                                    text = item,
                                    modifier = Modifier
                                        .weight(1F)
                                        .clickable { editingIndex = index })
                                IconButton(onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val newList =
                                        items.toMutableList().apply { removeAt(index) }
                                    onItemsChange(newList)
                                    if (index == editingIndex) {
                                        editingIndex = -1
                                    } else if (index < editingIndex) {
                                        editingIndex -= 1
                                    }
                                }) {
                                    Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.remove))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val newItem = "$item ${items.size + 1}"
                            val updatedItems = items + newItem
                            onItemsChange(updatedItems)
                            editingText.add(newItem)
                            editingIndex = items.size
                        }
                        .heightIn(min = 48.dp)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.add),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
