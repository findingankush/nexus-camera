package com.nexus.camera

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.exifinterface.media.ExifInterface
import androidx.core.content.ContextCompat
import java.io.File
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var filterStatus: TextView
    private lateinit var captureButton: TextView
    private lateinit var filterButtons: List<TextView>
    private var imageCapture: ImageCapture? = null
    private var frontCamera = false
    private var selectedFilter = "Natural"
    private var lastPhoto: Uri? = null
    private var busy = false

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else toast("Camera permission is needed to use Nexus Camera.")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 12, 25)
        window.navigationBarColor = Color.rgb(5, 12, 25)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        buildUi()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED) startCamera()
        else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()

    private fun shape(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            includeFontPadding = false
        }

    private fun buildUi() {
        val navy = Color.rgb(5, 12, 25)
        val cyan = Color.rgb(0, 205, 255)
        val white = Color.WHITE
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(navy)
            setPadding(dp(14), dp(8), dp(14), dp(10))
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(8), dp(4), dp(12))
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; weightSum = 1f }
        brand.addView(label("NEXUS CAMERA", 18f, white, true).apply { gravity = Gravity.START })
        brand.addView(label("CAPTURE YOUR WORLD", 9f, Color.rgb(115, 160, 185)).apply {
            gravity = Gravity.START
            setPadding(0, dp(4), 0, 0)
            letterSpacing = .18f
        })
        top.addView(brand, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val quality = label("MAX  •  JPEG", 10f, cyan, true).apply {
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = shape(Color.rgb(12, 35, 53), 18, Color.rgb(0, 100, 135))
        }
        top.addView(quality)

        val cameraFrame = FrameLayout(this).apply {
            background = shape(Color.rgb(12, 24, 39), 26)
            clipToOutline = true
        }
        previewView = PreviewView(this).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
        // COMPATIBLE mode uses a TextureView, allowing the hardware-accelerated
        // layer ColorMatrix to grade the actual live preview frames.
        previewView.setLayerType(View.LAYER_TYPE_HARDWARE, Paint().apply {
            colorFilter = ColorMatrixColorFilter(presetColorMatrix(selectedFilter))
        })
        cameraFrame.addView(previewView, FrameLayout.LayoutParams(-1, -1))

        val liveTag = label("●  LIVE", 10f, Color.WHITE, true).apply {
            setPadding(dp(11), dp(7), dp(11), dp(7))
            background = shape(0x99050C19.toInt(), 18)
        }
        val tagParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply {
            setMargins(dp(14), dp(14), 0, 0)
        }
        cameraFrame.addView(liveTag, tagParams)

        val flip = label("↻", 25f, white, true).apply {
            background = shape(0x99050C19.toInt(), 24)
            setOnClickListener { frontCamera = !frontCamera; startCamera() }
        }
        val flipParams = FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP or Gravity.END).apply {
            setMargins(0, dp(12), dp(12), 0)
        }
        cameraFrame.addView(flip, flipParams)

        val hint = label("NATURAL COLOUR  •  FULL RESOLUTION", 9f, Color.WHITE, true).apply {
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = shape(0x88050C19.toInt(), 14)
        }
        val hintParams = FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(12)
        }
        cameraFrame.addView(hint, hintParams)
        root.addView(top)
        root.addView(cameraFrame, LinearLayout.LayoutParams(-1, 0, 1f))

        filterStatus = label("CHOOSE YOUR LOOK", 10f, Color.rgb(128, 164, 185), true).apply {
            letterSpacing = .15f
            setPadding(0, dp(15), 0, dp(10))
        }
        root.addView(filterStatus)

        val names = listOf("Natural", "Warm", "Cool", "Cinematic")
        filterButtons = names.map { name ->
            label(name, 11f, white, name == selectedFilter).apply {
                setPadding(dp(13), dp(12), dp(13), dp(12))
                background = shape(
                    if (name == selectedFilter) Color.rgb(0, 115, 150) else Color.rgb(14, 29, 45),
                    18,
                    if (name == selectedFilter) cyan else Color.rgb(35, 58, 75)
                )
                setOnClickListener { chooseFilter(name) }
            }
        }
        val filterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        filterButtons.forEachIndexed { index, button ->
            val lp = LinearLayout.LayoutParams(0, -2, 1f).apply {
                if (index > 0) marginStart = dp(6)
            }
            filterRow.addView(button, lp)
        }
        root.addView(filterRow)

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(18), dp(4), dp(2))
        }
        val gallery = label("▧", 25f, white).apply {
            background = shape(Color.rgb(18, 34, 50), 18)
            setOnClickListener { openGallery() }
        }
        footer.addView(gallery, LinearLayout.LayoutParams(dp(54), dp(54)))
        val shutterWrap = FrameLayout(this).apply { }
        captureButton = label("●", 37f, cyan, true).apply {
            background = shape(Color.WHITE, 40, cyan)
            setOnClickListener { takePhoto() }
        }
        shutterWrap.addView(captureButton, FrameLayout.LayoutParams(dp(76), dp(76), Gravity.CENTER))
        footer.addView(shutterWrap, LinearLayout.LayoutParams(0, dp(80), 1f))
        val switch = label("↔", 25f, white).apply {
            background = shape(Color.rgb(18, 34, 50), 18)
            setOnClickListener { frontCamera = !frontCamera; startCamera() }
        }
        footer.addView(switch, LinearLayout.LayoutParams(dp(54), dp(54)))
        root.addView(footer)
        root.addView(label("Photos are saved to Pictures / NexusCamera", 10f,
            Color.rgb(105, 139, 160)).apply { setPadding(0, dp(5), 0, 0) })
        setContentView(root)
        updateFilterUi()
    }

    private fun chooseFilter(name: String) {
        selectedFilter = name
        applyPreviewFilter()
        updateFilterUi()
    }

    private fun applyPreviewFilter() {
        // Reapply the same matrix used by applyPreset() to the live TextureView.
        previewView.setLayerType(View.LAYER_TYPE_HARDWARE, Paint().apply {
            colorFilter = ColorMatrixColorFilter(presetColorMatrix(selectedFilter))
        })
        previewView.invalidate()
    }

    private fun presetColorMatrix(selected: String): ColorMatrix {
        val (contrast, saturation, warmth, brightness) = when (selected) {
            "Warm" -> floatArrayOf(1.08f, 1.10f, 1.07f, 1.015f)
            "Cool" -> floatArrayOf(1.10f, 1.08f, 0.95f, 1.01f)
            "Cinematic" -> floatArrayOf(1.16f, 0.92f, 0.98f, 0.99f)
            else -> floatArrayOf(1.13f, 1.16f, 1.035f, 1.02f)
        }
        val saturationMatrix = ColorMatrix().apply { setSaturation(saturation) }
        val contrastMatrix = ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, 128f * (1f - contrast),
            0f, contrast, 0f, 0f, 128f * (1f - contrast),
            0f, 0f, contrast, 0f, 128f * (1f - contrast),
            0f, 0f, 0f, 1f, 0f
        ))
        val toneMatrix = ColorMatrix(floatArrayOf(
            brightness * warmth, 0f, 0f, 0f, 0f,
            0f, brightness, 0f, 0f, 0f,
            0f, 0f, brightness / warmth, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        ))
        saturationMatrix.postConcat(contrastMatrix)
        saturationMatrix.postConcat(toneMatrix)
        return saturationMatrix
    }

    private fun updateFilterUi() {
        filterButtons.forEachIndexed { i, button ->
            val active = listOf("Natural", "Warm", "Cool", "Cinematic")[i] == selectedFilter
            button.background = shape(
                if (active) Color.rgb(0, 115, 150) else Color.rgb(14, 29, 45),
                18,
                if (active) Color.rgb(0, 205, 255) else Color.rgb(35, 58, 75)
            )
            button.setTextColor(if (active) Color.WHITE else Color.rgb(174, 197, 210))
            button.setTypeface(button.typeface, if (active) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
        filterStatus.text = "${selectedFilter.uppercase()} LOOK  •  LIVE + PHOTO"
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setJpegQuality(100)
                .build()
            val selector = if (frontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                else CameraSelector.DEFAULT_BACK_CAMERA
            try {
                provider.unbindAll()
                provider.bindToLifecycle(this, selector, preview, imageCapture)
            } catch (e: Exception) {
                toast("Camera could not start: ${e.localizedMessage}")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        if (busy) return
        val capture = imageCapture ?: run { toast("Camera is starting…"); return }
        busy = true
        captureButton.alpha = .45f
        val temp = File(cacheDir, "nexus_${System.currentTimeMillis()}.jpg")
        val options = ImageCapture.OutputFileOptions.Builder(temp).build()
        capture.takePicture(options, ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                    val filterAtCapture = selectedFilter
                    Thread {
                        var sourceBitmap: Bitmap? = null
                        var processedBitmap: Bitmap? = null
                        var outputUri: Uri? = null
                        try {
                            sourceBitmap = BitmapFactory.decodeFile(temp.absolutePath)
                                ?: throw IllegalStateException("Image could not be decoded")
                            val exif = ExifInterface(temp.absolutePath)
                            val orientation = exif.getAttributeInt(
                                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                            )
                            val rotation = when (orientation) {
                                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                                else -> 0f
                            }
                            val oriented = if (rotation != 0f) {
                                val matrix = Matrix().apply { postRotate(rotation) }
                                Bitmap.createBitmap(sourceBitmap, 0, 0, sourceBitmap.width,
                                    sourceBitmap.height, matrix, true).also {
                                    if (it !== sourceBitmap) { sourceBitmap.recycle(); sourceBitmap = it }
                                }
                            } else sourceBitmap!!
                            processedBitmap = applyPreset(oriented, filterAtCapture)
                            val values = ContentValues().apply {
                                put(MediaStore.Images.Media.DISPLAY_NAME, "Nexus_${System.currentTimeMillis()}.jpg")
                                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NexusCamera")
                                put(MediaStore.Images.Media.IS_PENDING, 1)
                            }
                            outputUri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                                ?: throw IllegalStateException("Could not create photo")
                            contentResolver.openOutputStream(outputUri!!)?.use {
                                if (!processedBitmap!!.compress(Bitmap.CompressFormat.JPEG, 98, it))
                                    throw IllegalStateException("JPEG encoding failed")
                            } ?: throw IllegalStateException("Could not write photo")
                            val publish = ContentValues().apply {
                                put(MediaStore.Images.Media.IS_PENDING, 0)
                            }
                            contentResolver.update(outputUri!!, publish, null, null)
                            lastPhoto = outputUri
                            runOnUiThread {
                                busy = false
                                captureButton.alpha = 1f
                                toast("Photo saved • Pictures/NexusCamera")
                            }
                        } catch (e: Exception) {
                            outputUri?.let { contentResolver.delete(it, null, null) }
                            runOnUiThread {
                                busy = false
                                captureButton.alpha = 1f
                                toast("Could not save photo: ${e.localizedMessage}")
                            }
                        } finally {
                            processedBitmap?.recycle()
                            sourceBitmap?.recycle()
                            temp.delete()
                        }
                    }.start()
                }
                override fun onError(exception: ImageCaptureException) {
                    busy = false
                    captureButton.alpha = 1f
                    temp.delete()
                    toast("Capture failed: ${exception.message}")
                }
            })
    }

    private fun applyPreset(source: Bitmap, selected: String): Bitmap {
        // Canvas applies the exact same Android ColorMatrix used by the live preview.
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(presetColorMatrix(selected))
        }
        Canvas(output).drawBitmap(source, 0f, 0f, paint)
        return output
    }

    private fun openGallery() {
        val uri = lastPhoto
        try {
            val intent = if (uri != null) Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
            }
            startActivity(intent)
        } catch (_: Exception) {
            toast("No gallery app found.")
        }
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
