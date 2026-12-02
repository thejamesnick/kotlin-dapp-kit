package com.example.dapp.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(primary = Color(0xFF5EC8D8), onPrimary = Color(0xFF002A31), background = Color(0xFF0D1318), surface = Color(0xFF0D1318))
private val Light = lightColorScheme(primary = Color(0xFF00687A))

/** Your brand colours go here. */
@Composable
fun DappTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
