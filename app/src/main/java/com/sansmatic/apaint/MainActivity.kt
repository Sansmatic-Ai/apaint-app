package com.sansmatic.apaint

import android.app.Activity
import android.content.ContentValues
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {

    private lateinit var drawing: DrawingView
    private lateinit var eraseButton: TextView
    private lateinit var sizeLabel: TextView
    private val swatches = ArrayList<View>()

    private var selectedColor = Color.BLACK
    private var erasing = false

    private val accent = Color.parseColor("#38E1B0")
    private val barColor = Color.parseColor("#171A22")
    private val buttonColor = Color.parseColor("#252A36")
    private val paper = Color.WHITE

    private val palette = intArrayOf(
        Color.parseColor("#111111"),
        Color.parseColor("#FFFFFF"),
        Color.parseColor("#E53935"),
        Color.parseColor("#FB8C00"),
        Color.parseColor("#FDD835"),
        Color.parseColor("#43A047"),
        Color.parseColor("#00ACC1"),
        Color.parseColor("#1E88E5"),
        Color.parseColor("#8E24AA"),
        Color.parseColor("#D81B60")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0E1016")
        window.navigationBarColor = Color.parseColor("#0E1016")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0E1016"))
        }

        drawing = DrawingView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            brushColor = selectedColor
            brushSize = 10f
        }
        root.addView(drawing)
        root.addView(buildToolbar())
        setContentView(root)

        // targetSdk 35 enforces edge-to-edge; keep the toolbar above the nav bar.
        root.setOnApplyWindowInsetsListener { view, insets ->
            val bottom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            } else {
                @Suppress("DEPRECATION")
                insets.systemWindowInsetBottom
            }
            view.setPadding(0, 0, 0, bottom)
            insets
        }
        root.requestApplyInsets()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun buildToolbar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply { setColor(barColor) }
        }

        val colorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        palette.forEach { colour -> colorRow.addView(colorDot(colour)) }

        val colorScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(colorRow)
        }
        bar.addView(
            colorScroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val sizeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(6))
        }
        sizeRow.addView(TextView(this).apply {
            text = "Size"
            setTextColor(Color.parseColor("#B9C2D6"))
            textSize = 13f
        })
        val seek = SeekBar(this).apply {
            max = 76
            progress = 10
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) min = 2
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accent)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(dp(10), 0, dp(10), 0)
        }
        sizeLabel = TextView(this).apply {
            text = "10 px"
            setTextColor(Color.parseColor("#B9C2D6"))
            textSize = 13f
            gravity = Gravity.END
            minWidth = dp(46)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                drawing.brushSize = progress.toFloat()
                sizeLabel.text = "$progress px"
            }

            override fun onStartTrackingTouch(bar: SeekBar?) = Unit
            override fun onStopTrackingTouch(bar: SeekBar?) = Unit
        })
        sizeRow.addView(seek)
        sizeRow.addView(sizeLabel)
        bar.addView(sizeRow)

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        actions.addView(action("Undo") { drawing.undo() })
        eraseButton = action("Eraser") { setErasing(!erasing) }
        actions.addView(eraseButton)
        actions.addView(action("Clear") { drawing.clear() })
        actions.addView(action("Save") { saveDrawing() })
        bar.addView(actions)

        refreshSwatches()
        return bar
    }

    private fun colorDot(colour: Int): View {
        val size = dp(32)
        val dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = dp(8)
            }
            tag = colour
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(colour)
                setStroke(dp(2), Color.parseColor("#33FFFFFF"))
            }
            isClickable = true
            setOnClickListener {
                selectedColor = colour
                drawing.brushColor = colour
                setErasing(false)
            }
        }
        swatches.add(dot)
        return dot
    }

    private fun refreshSwatches() {
        for (dot in swatches) {
            val shape = dot.background as GradientDrawable
            val isSelected = !erasing && dot.tag == selectedColor
            if (isSelected) {
                shape.setStroke(dp(3), accent)
            } else {
                shape.setStroke(dp(1), Color.parseColor("#33FFFFFF"))
            }
        }
    }

    private fun action(label: String, onClick: () -> Unit): TextView {
        val button = TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(12), dp(6), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(buttonColor)
            }
            isClickable = true
            setOnClickListener { onClick() }
        }
        button.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            .apply { marginStart = dp(4); marginEnd = dp(4) }
        return button
    }

    private fun setErasing(on: Boolean) {
        erasing = on
        drawing.erasing = on
        val shape = eraseButton.background as GradientDrawable
        shape.setColor(if (on) accent else buttonColor)
        eraseButton.setTextColor(if (on) Color.parseColor("#0E1016") else Color.WHITE)
        refreshSwatches()
    }

    private fun saveDrawing() {
        try {
            if (drawing.width == 0 || drawing.height == 0) {
                toast("Nothing to save yet")
                return
            }
            val bitmap = Bitmap.createBitmap(
                drawing.width, drawing.height, Bitmap.Config.ARGB_8888
            )
            drawing.draw(Canvas(bitmap))
            val name = "APaint_${System.currentTimeMillis()}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/APaint"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
                ) ?: throw IllegalStateException("Could not create image entry")
                contentResolver.openOutputStream(uri)?.use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                contentResolver.update(uri, values, null, null)
                toast("Saved to Pictures/APaint")
            } else {
                val dir = File(
                    getExternalFilesDir(Environment.DIRECTORY_PICTURES), "APaint"
                )
                dir.mkdirs()
                val file = File(dir, name)
                FileOutputStream(file).use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                toast("Saved: ${file.absolutePath}")
            }
        } catch (t: Throwable) {
            toast("Save failed: ${t.message}")
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
