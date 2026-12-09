package com.thivyanstudios.hark.presentation.theme

import androidx.compose.ui.graphics.Color

/*
 * Hark brand palette, fixed (no wallpaper "dynamic colour", which gave every app on the phone the
 * same pale brown). Deep ink-blue surfaces, one luminous teal for the thing to press and the live
 * value, coral only for recording. Contrast measured (WCAG):
 *   dark : Ink/Night 17.1  InkSoft/Night 9.2  InkSoft/Card 7.6  Teal/Night 11.9  TealInk/Teal 10.7
 *   light: Slate/Paper 16.3  SlateSoft/Paper 6.8  white/TealDeep 6.6  TealDeep/Paper 6.2
 */

// Dark
val Night = Color(0xFF0B1016)        // background
val NightRaised = Color(0xFF121922)  // surface, sheets, bottom bar
val NightCard = Color(0xFF1B2430)    // containers (scene chips, rows)
val NightLine = Color(0xFF3B4C5D)    // ring track, outlines
val Ink = Color(0xFFEEF3F7)
val InkSoft = Color(0xFFA9B6C3)
val Teal = Color(0xFF5CE1C6)         // accent (dark)
val TealInk = Color(0xFF00201A)      // on Teal

// Light
val Paper = Color(0xFFF5F7F9)
val PaperRaised = Color(0xFFFFFFFF)
val PaperCard = Color(0xFFE6ECF1)
val PaperLine = Color(0xFFC3CED8)
val Slate = Color(0xFF121A22)
val SlateSoft = Color(0xFF4A5866)
val TealDeep = Color(0xFF00695B)     // accent (light)

// Signals
val Coral = Color(0xFFFF7F6E)        // recording
val LiveGreen = Color(0xFF6FD38A)
val LagRed = Color(0xFFFF7F6E)
val SlightLagAmber = Color(0xFFF2C14E)
