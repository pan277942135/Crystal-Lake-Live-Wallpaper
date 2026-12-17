package com.example.ui

import android.content.Context
import android.opengl.GLSurfaceView
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import com.example.renderer.CrystalLakeRenderer
import com.example.viewmodel.CrystalLakeViewModel

class CrystalLakeGLSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {

    private lateinit var renderer: CrystalLakeRenderer
    private var viewModel: CrystalLakeViewModel? = null
    private lateinit var gestureDetector: GestureDetector

    init {
        setEGLContextClientVersion(3)
    }

    fun init(vm: CrystalLakeViewModel) {
        viewModel = vm
        renderer = CrystalLakeRenderer(
            context = context,
            getMotionIntensity = { vm.motionIntensity.value },
            getFlowSpeed = { vm.flowSpeed.value },
            getBubbleMode = { vm.bubbleMode.value },
            getIsCompareMode = { vm.isCompareMode.value }
        )
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY

        gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                viewModel?.setShowSettings(true)
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                viewModel?.setCompareMode(true)
            }

            override fun onDown(e: MotionEvent): Boolean {
                return true
            }
        })
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(event)
        when (event.action) {
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                viewModel?.setCompareMode(false)
            }
        }
        return true
    }
}
