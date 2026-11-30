package com.poznote.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatAlignLeft
import androidx.compose.material.icons.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.util.TableData

@Composable
fun TableEditorDialog(
    initial: TableData,
    onDismiss: () -> Unit,
    onSave: (TableData) -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val normalized = remember(initial) { initial.normalized() }
    var rows by remember(initial) { mutableStateOf(normalized.rows) }
    var alignments by remember(initial) { mutableStateOf(normalized.alignments) }
    var selectedRow by remember(initial) { mutableIntStateOf(0) }
    var selectedColumn by remember(initial) { mutableIntStateOf(0) }

    val columns = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1

    fun setCell(row: Int, column: Int, value: String) {
        rows = rows.mapIndexed { r, cells ->
            if (r != row) cells else cells.mapIndexed { c, cell -> if (c == column) value else cell }
        }
    }

    fun addRow() {
        val at = (selectedRow + 1).coerceIn(0, rows.size)
        rows = rows.toMutableList().apply { add(at, List(columns) { "" }) }
        selectedRow = at
    }

    fun deleteRow() {
        if (rows.size <= 1) return
        rows = rows.toMutableList().apply { removeAt(selectedRow) }
        selectedRow = selectedRow.coerceAtMost(rows.lastIndex)
    }

    fun addColumn() {
        val at = (selectedColumn + 1).coerceIn(0, columns)
        rows = rows.map { cells -> cells.toMutableList().apply { add(at, "") } }
        alignments = alignments.toMutableList().apply { add(at, "") }
        selectedColumn = at
    }

    fun deleteColumn() {
        if (columns <= 1) return
        rows = rows.map { cells -> cells.toMutableList().apply { removeAt(selectedColumn) } }
        alignments = alignments.toMutableList().apply { removeAt(selectedColumn) }
        selectedColumn = selectedColumn.coerceAtMost(columns - 2)
    }

    fun toggleAlignment() {
        val current = alignments.getOrElse(selectedColumn) { "" }
        val next = when (current) {
            "left" -> "center"
            "center" -> "right"
            "right" -> ""
            else -> "left"
        }
        alignments = alignments.toMutableList().apply {
            while (size <= selectedColumn) add("")
            this[selectedColumn] = next
        }
    }

    val alignmentIcon: ImageVector = when (alignments.getOrElse(selectedColumn) { "" }) {
        "center" -> Icons.Outlined.FormatAlignCenter
        "right" -> Icons.Outlined.FormatAlignRight
        else -> Icons.Outlined.FormatAlignLeft
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .appSafeDrawingPadding()
                .imePadding(),
            color = palette.background,
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Назад", tint = palette.text)
                    }
                    Icon(
                        Icons.Outlined.GridOn,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Таблица", style = MaterialTheme.typography.titleMedium, color = palette.text)
                        Text(
                            "${rows.size} × $columns",
                            color = palette.textMuted,
                            fontSize = 10.sp,
                        )
                    }
                    Button(
                        onClick = { onSave(TableData(rows, alignments).normalized()) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                        shape = RoundedCornerShape(8.dp),
                    ) { Text("Сохранить", fontSize = 12.sp) }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TableAction(Icons.Outlined.Add, "Строка", onClick = ::addRow)
                    TableAction(Icons.Outlined.Remove, "Строка", enabled = rows.size > 1, onClick = ::deleteRow)
                    Spacer(Modifier.width(8.dp))
                    TableAction(Icons.Outlined.Add, "Столбец", onClick = ::addColumn)
                    TableAction(Icons.Outlined.Remove, "Столбец", enabled = columns > 1, onClick = ::deleteColumn)
                    Spacer(Modifier.width(8.dp))
                    TableAction(alignmentIcon, "Выравнивание", onClick = ::toggleAlignment)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Column(Modifier.padding(bottom = 180.dp)) {
                        Row {
                            Spacer(Modifier.width(34.dp))
                            for (column in 0 until columns) {
                                Box(
                                    modifier = Modifier
                                        .width(150.dp)
                                        .height(30.dp)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (column == selectedColumn) palette.accentSoft else Color.Transparent
                                        )
                                        .clickable { selectedColumn = column },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        columnName(column),
                                        color = if (column == selectedColumn) palette.accent else palette.textMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        rows.forEachIndexed { rowIndex, cells ->
                            Row {
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(48.dp)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (rowIndex == selectedRow) palette.accentSoft else Color.Transparent
                                        )
                                        .clickable { selectedRow = rowIndex },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        (rowIndex + 1).toString(),
                                        color = if (rowIndex == selectedRow) palette.accent else palette.textSubtle,
                                        fontSize = 10.sp,
                                    )
                                }
                                for (column in 0 until columns) {
                                    TableCell(
                                        value = cells.getOrElse(column) { "" },
                                        isHeader = rowIndex == 0,
                                        selected = rowIndex == selectedRow && column == selectedColumn,
                                        onFocus = {
                                            selectedRow = rowIndex
                                            selectedColumn = column
                                        },
                                        onValueChange = { setCell(rowIndex, column, it) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    TextButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (enabled) palette.accent else palette.textSubtle,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            label,
            color = if (enabled) palette.textSecondary else palette.textSubtle,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun TableCell(
    value: String,
    isHeader: Boolean,
    selected: Boolean,
    onFocus: () -> Unit,
    onValueChange: (String) -> Unit,
) {
    val palette = LocalPoznotePalette.current
    Box(
        modifier = Modifier
            .width(150.dp)
            .height(48.dp)
            .padding(2.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (isHeader) palette.surfaceAlt else palette.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) palette.accent else palette.borderLight,
                shape = RoundedCornerShape(4.dp),
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onFocus() },
            textStyle = TextStyle(
                color = palette.text,
                fontSize = 14.sp,
                fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
            ),
            singleLine = true,
            cursorBrush = SolidColor(palette.accent),
        )
    }
}

private fun columnName(index: Int): String {
    var value = index + 1
    val builder = StringBuilder()
    while (value > 0) {
        val remainder = (value - 1) % 26
        builder.insert(0, ('A'.code + remainder).toChar())
        value = (value - 1) / 26
    }
    return builder.toString()
}
