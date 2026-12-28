package com.example.leech.view

import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.leech.R
import com.example.leech.model.LoginForm
import com.example.leech.ui.theme.FieldBackground
import com.example.leech.ui.theme.FieldText
import com.example.leech.ui.theme.LeechTheme

@Composable
fun LoginScreen(
    form: LoginForm,
    @StringRes message: Int?,
    onLoginChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    busy: Boolean = false,
    onRegister: () -> Unit
) {
    val fieldShape = RoundedCornerShape(20.dp)
    val fieldModifier = Modifier.fillMaxWidth().then(
        if (MaterialTheme.colorScheme.surface == FieldBackground) {
            Modifier.border(1.dp, MaterialTheme.colorScheme.outline, fieldShape)
        } else {
            Modifier
        }
    )
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = FieldBackground,
        unfocusedContainerColor = FieldBackground,
        focusedTextColor = FieldText,
        unfocusedTextColor = FieldText,
        focusedLabelColor = FieldText,
        unfocusedLabelColor = FieldText,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        cursorColor = FieldText
    )

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
                Text(stringResource(R.string.login_title), style = MaterialTheme.typography.titleLarge)

                TextField(
                    value = form.login,
                    onValueChange = onLoginChange,
                    label = { Text(stringResource(R.string.login_label)) },
                    singleLine = true,
                    modifier = fieldModifier,
                    shape = fieldShape,
                    colors = fieldColors
                )

                TextField(
                    value = form.password,
                    onValueChange = onPasswordChange,
                    label = { Text(stringResource(R.string.password_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = fieldModifier,
                    shape = fieldShape,
                    colors = fieldColors
                )

                Button(onClick = onSubmit, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (busy) R.string.login_wait else R.string.login_button))
                }
                TextButton(onClick = onRegister, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.register_button), color = MaterialTheme.colorScheme.onSurface)
                }
                if (message != null) {
                    Text(
                        text = stringResource(message),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = if (message == R.string.registration_demo) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun LoginPreview() {
    LeechTheme {
        LoginScreen(LoginForm(), null, {}, {}, {}, onRegister = {})
    }
}
