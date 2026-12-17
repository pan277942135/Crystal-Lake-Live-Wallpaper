package com.example.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CrystalLakeViewModel : ViewModel() {
    private val _motionIntensity = MutableStateFlow(55.0f)
    val motionIntensity: StateFlow<Float> = _motionIntensity.asStateFlow()

    private val _flowSpeed = MutableStateFlow(1.0f)
    val flowSpeed: StateFlow<Float> = _flowSpeed.asStateFlow()

    private val _bubbleMode = MutableStateFlow(2) // 0: Off, 1: Low, 2: Standard
    val bubbleMode: StateFlow<Int> = _bubbleMode.asStateFlow()

    private val _isCompareMode = MutableStateFlow(false)
    val isCompareMode: StateFlow<Boolean> = _isCompareMode.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    fun setMotionIntensity(value: Float) {
        _motionIntensity.value = value.coerceIn(0.0f, 100.0f)
    }

    fun setFlowSpeed(value: Float) {
        _flowSpeed.value = value
    }

    fun setBubbleMode(mode: Int) {
        _bubbleMode.value = mode
    }

    fun setCompareMode(compare: Boolean) {
        _isCompareMode.value = compare
    }

    fun setShowSettings(show: Boolean) {
        _showSettings.value = show
    }

    fun resetDefaults() {
        _motionIntensity.value = 55.0f
        _flowSpeed.value = 1.0f
        _bubbleMode.value = 2
    }
}
