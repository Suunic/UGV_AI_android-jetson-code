package com.example.test_ugv_controller

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class joystick(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var centerXCoords = 0f //Centro das coordenadas no eixo do X
    private var centerYCoords = 0f//Centro das coordenadas no eixo do Y
    private var rad = 100f //Raio (zona de movimento do joystick)
    private var tempXCoords = 0f //Coordenadas X do Joystick (enquanto se está a mover)
    private var tempYCoords = 0f //Coordenadas Y do Joystick (enquanto se está a mover)
    private var tempRad = 20f //Raio da bolinha do joystick
    private var isTouching = false

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val x = event.x
                val y = event.y
                // Distância entre a posição do joystick e o centro(nova e o centro)
                val dx = x - centerXCoords
                val dy = y - centerYCoords
                val distance = Math.sqrt((dx*dx + dy*dy).toDouble()).toFloat()

                if (distance > rad) {
                    //Para o joystick não sair do circulo grande
                    val angle = Math.atan2(dy.toDouble(), dx.toDouble())
                    tempXCoords = centerXCoords + rad * Math.cos(angle).toFloat()
                    tempYCoords = centerYCoords + rad * Math.sin(angle).toFloat()
                } else {
                    //
                    tempXCoords = x
                    tempYCoords = y
                }
                isTouching = true
                invalidate()
                // Calcular valores normalizados (-1 a 1)
                val normX = (tempXCoords - centerXCoords) / rad
                val normY = -((tempYCoords - centerYCoords) / rad)
                // Chamar o listener
                listener?.onJoystickMove(normX, normY) // ? - significa que se não for um valor nulo, faz X
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // Volta ao centro caso do operador largar o joystick
                tempXCoords = centerXCoords
                tempYCoords = centerYCoords
                isTouching = false
                invalidate()
                listener?.onJoystickMove(0f, 0f)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    interface JoystickListener {
        fun onJoystickMove(x: Float, y: Float) // x,y entre -1 e 1
    }
    private var listener: JoystickListener? = null
    fun setJoystickListener(listener: JoystickListener) {
        this.listener = listener
    }



    private val paintOuter = Paint().apply {
        color = Color.parseColor("#7d7d79")
        style = Paint.Style.FILL
    }
    private val paintHandle = Paint().apply {
        color = Color.parseColor("#FF4081")
        style = Paint.Style.FILL
    }

    private val paintLine = Paint().apply {
        color = Color.parseColor("#000000")
        style = Paint.Style.FILL
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        centerXCoords = w / 2f //width
        centerYCoords = h / 2f //height
        rad = Math.min(w, h) * 0.4f
        tempRad = rad * 0.3f
        tempXCoords = centerXCoords
        tempYCoords = centerYCoords
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Desenhar o círculo externo
        canvas.drawCircle(centerXCoords, centerYCoords, rad, paintOuter)
        // Desenhar o handle (bola interna)
        canvas.drawCircle(tempXCoords, tempYCoords, tempRad, paintHandle)
        //Desenhar linhas
        canvas.drawLine(centerXCoords,centerYCoords-rad,centerXCoords, centerYCoords+rad, paintLine )
        canvas.drawLine(centerXCoords-rad,centerYCoords,centerXCoords+rad, centerYCoords, paintLine )

    }



}