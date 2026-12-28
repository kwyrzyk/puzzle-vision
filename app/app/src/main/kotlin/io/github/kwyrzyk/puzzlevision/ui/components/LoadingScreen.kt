package io.github.kwyrzyk.puzzlevision.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Empty background until a screen has its data, so the screen shows up whole. */
@Composable
fun LoadingScreen() = Box(Modifier.fillMaxSize().background(Palette.Background))
