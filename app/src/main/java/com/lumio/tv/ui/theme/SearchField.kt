package com.lumio.tv.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

/**
 * Caixa de texto que NÃO abre o teclado só de passar o foco por ela.
 * Mostra um botão; o teclado só abre quando você aperta OK nele.
 */
@Composable
fun TvSearchField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
) {
    var editing by remember { mutableStateOf(false) }
    var focusedOnce by remember { mutableStateOf(false) }
    var returnFocus by remember { mutableStateOf(false) }
    val fieldFocus = remember { FocusRequester() }
    val buttonFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun finish() {
        keyboard?.hide()
        editing = false
        focusedOnce = false
        returnFocus = true
    }

    if (!editing) {
        LaunchedEffect(returnFocus) {
            if (returnFocus) { runCatching { buttonFocus.requestFocus() }; returnFocus = false }
        }
        FocusCard(
            onClick = { editing = true },
            modifier = modifier.fillMaxWidth().height(54.dp).focusRequester(buttonFocus),
            shape = shape,
            focusedScale = 1.02f,
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    value.ifEmpty { placeholder },
                    fontSize = 17.sp,
                    color = if (value.isEmpty()) Palette.Muted else Palette.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text("OK para digitar", fontSize = 13.sp, color = Palette.Muted)
            }
        }
    } else {
        LaunchedEffect(Unit) {
            // espera um quadro para a caixa de texto existir antes de pedir o foco e o teclado
            kotlinx.coroutines.delay(50)
            runCatching { fieldFocus.requestFocus() }
            keyboard?.show()
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Palette.Text, fontSize = 18.sp),
            cursorBrush = SolidColor(Palette.Accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { finish() }, onDone = { finish() }),
            modifier = modifier.fillMaxWidth().height(54.dp)
                .focusRequester(fieldFocus)
                .onFocusChanged { state ->
                    if (state.isFocused) focusedOnce = true
                    else if (focusedOnce) { editing = false; focusedOnce = false; keyboard?.hide() }
                }
                .clip(shape)
                .background(Palette.Card)
                .border(BorderStroke(2.dp, Palette.Accent), shape),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, fontSize = 16.sp, color = Palette.Muted)
                    inner()
                }
            },
        )
    }
}

