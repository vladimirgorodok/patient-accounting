package com.mypractice.patients.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mypractice.patients.data.supabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import kotlinx.coroutines.launch

@Composable
fun LoginScreen() {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ex = LocalExtra.current

    Box(Modifier.fillMaxSize().systemBarsPadding()) {
        SquareIconButton(
            icon = Icons.Default.Palette,
            description = "Оформление",
            onClick = { showTheme = true },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandMark(size = 72.dp, corner = 22.dp)
            Spacer(Modifier.padding(top = 12.dp))
            Text(
                "Практика",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                "Учёт пациентов, записей и оплат",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.padding(top = 20.dp))
            AppCard(padding = PaddingValues(20.dp)) {
                Field("Email", email, { email = it }, keyboardType = KeyboardType.Email)
                Field(
                    "Пароль",
                    password,
                    { password = it },
                    keyboardType = KeyboardType.Password,
                    password = true,
                )
                error?.let {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ex.dangerSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            it,
                            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            color = ex.danger,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                GradientButton(
                    text = if (busy) "Вход…" else "Войти",
                    enabled = !busy,
                    onClick = {
                        if (email.isBlank() || password.isBlank()) return@GradientButton
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                supabase.auth.signInWith(Email) {
                                    this.email = email.trim()
                                    this.password = password
                                }
                            } catch (e: Exception) {
                                error = "Ошибка входа: проверьте email и пароль"
                            } finally {
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    "Доступ выдаёт администратор",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showTheme) ThemeDialog(onDismiss = { showTheme = false })
}
