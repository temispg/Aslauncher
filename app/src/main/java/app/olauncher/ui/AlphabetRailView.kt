package app.olauncher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import app.olauncher.R
import app.olauncher.data.DrawerCharacterModel

class AlphabetRailView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val characters = ('A'..'Z').map { it.toString() }.toMutableList()
    private var characterModels: List<DrawerCharacterModel> = characters.map {
        DrawerCharacterModel(character = it, inRange = false)
    }

    private var selectedIndex = -1
    private var isTouching = false

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11f, resources.displayMetrics)
    }

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var activeColor: Int = 0
    private var selectedColor: Int = 0

    private val circleRadius = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 3f, resources.displayMetrics)

    var onCharacterSelected: ((String) -> Unit)? = null
    var onTouchStateChanged: ((Boolean) -> Unit)? = null

    init {
        resolveColors()
    }

    private fun resolveColors() {
        val typedValue = TypedValue()
        val theme = context.theme

        theme.resolveAttribute(R.attr.primaryColor, typedValue, true)
        activeColor = typedValue.data

        selectedColor = activeColor
    }

    fun updateCharacters(inRangeChars: Set<String>) {
        characterModels = characters
            .filter { it in inRangeChars }
            .map { DrawerCharacterModel(character = it, inRange = true) }
        invalidate()
    }

    fun setActiveCharacter(character: String?) {
        if (character == null) {
            isTouching = false
            selectedIndex = -1
        } else {
            val index = characterModels.indexOfFirst { it.character == character }
            if (index >= 0) {
                isTouching = true
                selectedIndex = index
            }
        }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 24f, resources.displayMetrics).toInt()
        val width = resolveSize(desiredWidth, widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (characterModels.isEmpty()) return

        val totalHeight = height.toFloat()
        val charHeight = totalHeight / characterModels.size
        val textCenterX = width / 2f + circleRadius

        textPaint.textSize = charHeight.coerceAtMost(
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12f, resources.displayMetrics)
        )

        val fontMetrics = textPaint.fontMetrics
        val textOffset = (fontMetrics.bottom - fontMetrics.top) / 2f - fontMetrics.bottom

        for (i in characterModels.indices) {
            val model = characterModels[i]
            val centerY = charHeight * i + charHeight / 2f
            val isSelected = i == selectedIndex && isTouching

            textPaint.color = if (isSelected) selectedColor else activeColor
            textPaint.alpha = if (isSelected) 255 else 200

            // Draw small circle indicator to the left of the selected letter
            if (isSelected) {
                circlePaint.color = selectedColor
                circlePaint.alpha = 255
                val circleX = textCenterX - textPaint.measureText(model.character) / 2f - circleRadius * 2
                canvas.drawCircle(circleX, centerY, circleRadius, circlePaint)
            }

            canvas.drawText(model.character, textCenterX, centerY + textOffset, textPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                isTouching = true
                val index = getIndexForY(event.y)
                if (index != selectedIndex) {
                    selectedIndex = index
                    characterModels.getOrNull(index)?.let {
                        onCharacterSelected?.invoke(it.character)
                    }
                    invalidate()
                }
                if (event.action == MotionEvent.ACTION_DOWN) {
                    onTouchStateChanged?.invoke(true)
                    characterModels.getOrNull(index)?.let {
                        onCharacterSelected?.invoke(it.character)
                    }
                }
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isTouching = false
                selectedIndex = -1
                onTouchStateChanged?.invoke(false)
                invalidate()
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun getIndexForY(y: Float): Int {
        if (characterModels.isEmpty()) return -1
        val charHeight = height.toFloat() / characterModels.size
        val index = (y / charHeight).toInt()
        return index.coerceIn(0, characterModels.size - 1)
    }
}
