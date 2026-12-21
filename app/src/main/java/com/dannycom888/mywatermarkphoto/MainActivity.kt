package com.dannycom888.mywatermarkphoto

import android.Manifest
import android.app.AlertDialog
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.activity.ComponentActivity
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private lateinit var prefs: Prefs
    private lateinit var s: AppStrings
    private lateinit var locationHelper: LocationHelper

    // UI
    private lateinit var cameraContainer: FrameLayout
    private lateinit var reviewContainer: FrameLayout
    private lateinit var previewView: PreviewView
    private lateinit var overlay: WatermarkOverlayView
    private lateinit var titleText: TextView
    private lateinit var zhButton: Button
    private lateinit var enButton: Button
    private lateinit var placesButton: Button
    private lateinit var addressText: TextView
    private lateinit var gpsStatusText: TextView
    private lateinit var refreshButton: Button
    private lateinit var tagsRow: LinearLayout
    private lateinit var addTagButton: Button
    private lateinit var remarkEdit: EditText
    private lateinit var flashButton: Button
    private lateinit var switchButton: Button
    private lateinit var shutterButton: Button
    private lateinit var deniedPanel: LinearLayout
    private lateinit var deniedText: TextView
    private lateinit var grantButton: Button
    private lateinit var reviewImage: ImageView
    private lateinit var reviewAddressText: TextView
    private lateinit var reviewRemarkText: TextView
    private lateinit var retakeButton: Button
    private lateinit var saveButton: Button
    private lateinit var saveProgress: ProgressBar

    // State
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var flashMode = ImageCapture.FLASH_MODE_OFF
    private var currentFix: Location? = null
    private var addressValue: String = ""
    private var addressEdited = false
    private var remarkValue: String = ""
    private var captureDate: Date = Date()

    /** GPS fix frozen at shutter time, so EXIF/place-saving match the photo, not the save tap. */
    private var captureFix: Location? = null
    /**
     * Address text frozen at shutter time, like [captureFix]. Live GPS
     * updates during review must not silently change the address that gets
     * burned in; only the user's own review-screen edit may change it.
     */
    private var captureAddress: String = ""
    private var capturedBitmap: Bitmap? = null
    private var capturedFile: File? = null
    private var saving = false

    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockTick = object : Runnable {
        override fun run() {
            if (cameraContainer.visibility == View.VISIBLE) {
                val now = Date()
                overlay.timeText = DateTimeFmt.timeText(now)
                overlay.dateText = DateTimeFmt.dateText(now, prefs.lang)
                overlay.invalidate()
            }
            clockHandler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        s = stringsFor(prefs.lang)
        locationHelper = LocationHelper(this)
        // Remark starts blank on every launch: type/select one to have a
        // remark line; leave it blank and the photo has no remark line.
        remarkValue = ""
        buildUi()
        applyLanguage()
        rebuildTags()
        remarkEdit.setText(remarkValue)
        resolveAddress()
        updateOverlayTexts()

        locationHelper.onFix = { loc ->
            currentFix = loc
            runOnUiThread {
                resolveAddress()
                updateOverlayTexts()
            }
        }

        if (hasCameraPermission()) {
            startCamera()
        } else {
            deniedPanel.visibility = View.VISIBLE
        }
        requestMissingPermissions()
        if (hasLocationPermission()) locationHelper.start() else gpsStatusText.text = s.noFix
    }

    override fun onResume() {
        super.onResume()
        clockHandler.post(clockTick)
        if (hasLocationPermission()) locationHelper.start()
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacks(clockTick)
        locationHelper.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        ioExecutor.shutdown()
    }

    // ---------- UI construction ----------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun roundedBg(color: Int, radiusDp: Int = 8): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
        }

    private fun buildUi() {
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }

        // Camera screen
        cameraContainer = FrameLayout(this)
        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
        cameraContainer.addView(
            previewView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        overlay = WatermarkOverlayView(this)
        cameraContainer.addView(
            overlay,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        previewView.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                tapToFocus(event.x, event.y)
                v.performClick()
            }
            true
        }

        // Top bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(6))
            setBackgroundColor(Color.argb(120, 0, 0, 0))
        }
        titleText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 18f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        topBar.addView(titleText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        zhButton = langButton("中") { setLang(Lang.ZH) }
        enButton = langButton("EN") { setLang(Lang.EN) }
        topBar.addView(zhButton)
        topBar.addView(enButton)
        placesButton = smallButton { showSettingsDialog() }
        topBar.addView(placesButton)
        cameraContainer.addView(
            topBar,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP),
        )

        // Bottom panel
        val bottomPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(14))
            setBackgroundColor(Color.argb(225, 0, 0, 0))
        }
        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addressText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = roundedBg(Color.rgb(42, 42, 42))
            setOnClickListener { editAddressDialog(review = false) }
        }
        addressRow.addView(addressText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        gpsStatusText = TextView(this).apply {
            setTextColor(Color.LTGRAY)
            textSize = 12f
            setPadding(dp(8), 0, dp(4), 0)
        }
        addressRow.addView(gpsStatusText)
        refreshButton = smallButton {
            addressEdited = false
            gpsStatusText.text = s.locating
            locationHelper.stop()
            if (hasLocationPermission()) locationHelper.start()
            resolveAddress()
            updateOverlayTexts()
        }
        addressRow.addView(refreshButton)
        bottomPanel.addView(addressRow)

        val tagsScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val tagsWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tagsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tagsWrap.addView(tagsRow)
        addTagButton = smallButton { addTagDialog() }
        tagsWrap.addView(addTagButton)
        tagsScroll.addView(tagsWrap)
        bottomPanel.addView(tagsScroll)

        remarkEdit = EditText(this).apply {
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(176, 176, 176))
            textSize = 16f
            isSingleLine = true
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = roundedBg(Color.rgb(42, 42, 42))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun afterTextChanged(e: Editable?) {
                    remarkValue = e?.toString() ?: ""
                    updateOverlayTexts()
                }
            })
        }
        bottomPanel.addView(
            remarkEdit,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            },
        )

        val shutterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
        }
        flashButton = smallButton { cycleFlash() }
        shutterRow.addView(flashButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        shutterButton = Button(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
                setStroke(dp(4), Color.LTGRAY)
            }
            setOnClickListener { takePhoto() }
        }
        shutterRow.addView(shutterButton, LinearLayout.LayoutParams(dp(72), dp(72)))
        switchButton = smallButton {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            startCamera()
        }
        switchButton.text = "⇄"
        shutterRow.addView(switchButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bottomPanel.addView(shutterRow)

        cameraContainer.addView(
            bottomPanel,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM),
        )
        // Keep the live watermark preview fully above the bottom panel so
        // the panel never covers it or shows through the input fields.
        bottomPanel.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            val h = bottom - top
            if (h > 0 && h != oldBottom - oldTop) {
                val lp = overlay.layoutParams as FrameLayout.LayoutParams
                if (lp.bottomMargin != h) {
                    lp.bottomMargin = h
                    overlay.layoutParams = lp
                }
            }
        }

        // Permission denied panel
        deniedPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        deniedText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
        }
        deniedPanel.addView(deniedText)
        grantButton = smallButton { requestMissingPermissions() }
        deniedPanel.addView(grantButton)
        cameraContainer.addView(
            deniedPanel,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )

        root.addView(cameraContainer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Review screen
        reviewContainer = FrameLayout(this).apply {
            visibility = View.GONE
            setBackgroundColor(Color.BLACK)
        }
        reviewImage = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        reviewContainer.addView(
            reviewImage,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        val reviewPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(14))
            setBackgroundColor(Color.argb(225, 0, 0, 0))
        }
        reviewAddressText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = roundedBg(Color.rgb(42, 42, 42))
            setOnClickListener { editAddressDialog(review = true) }
        }
        reviewPanel.addView(reviewAddressText)
        reviewRemarkText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = roundedBg(Color.rgb(42, 42, 42))
            setOnClickListener { editRemarkDialog() }
        }
        reviewPanel.addView(
            reviewRemarkText,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            },
        )
        val reviewButtons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
        }
        retakeButton = smallButton { showCamera() }
        reviewButtons.addView(retakeButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        saveProgress = ProgressBar(this).apply { visibility = View.GONE }
        reviewButtons.addView(saveProgress)
        saveButton = Button(this).apply {
            setTextColor(Color.BLACK)
            background = roundedBg(WatermarkRenderer.BAR_COLOR, 10)
            setOnClickListener { savePhoto() }
        }
        reviewButtons.addView(saveButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        reviewPanel.addView(reviewButtons)
        reviewContainer.addView(
            reviewPanel,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM),
        )
        root.addView(reviewContainer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        setContentView(root)
    }

    private fun langButton(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 13f
            minWidth = dp(44)
            setOnClickListener { onClick() }
        }

    private fun smallButton(onClick: () -> Unit): Button =
        Button(this).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
            background = roundedBg(Color.argb(90, 255, 255, 255), 10)
            setOnClickListener { onClick() }
        }

    private fun styleLangButtons() {
        val gold = WatermarkRenderer.BAR_COLOR
        val dark = Color.argb(90, 255, 255, 255)
        zhButton.background = roundedBg(if (prefs.lang == Lang.ZH) gold else dark, 20)
        zhButton.setTextColor(if (prefs.lang == Lang.ZH) Color.BLACK else Color.WHITE)
        enButton.background = roundedBg(if (prefs.lang == Lang.EN) gold else dark, 20)
        enButton.setTextColor(if (prefs.lang == Lang.EN) Color.BLACK else Color.WHITE)
    }

    private fun setLang(lang: Lang) {
        prefs.lang = lang
        s = stringsFor(lang)
        applyLanguage()
        updateOverlayTexts()
        if (reviewContainer.visibility == View.VISIBLE) renderReviewPreview()
    }

    private fun applyLanguage() {
        titleText.text = s.title
        placesButton.text = s.settings
        refreshButton.text = s.refreshLocation
        addTagButton.text = s.addTag
        remarkEdit.hint = s.remarkHint
        deniedText.text = s.cameraDenied
        grantButton.text = s.grant
        retakeButton.text = s.retake
        saveButton.text = s.save
        updateFlashLabel()
        styleLangButtons()
        updateLocationChrome()
        updateAddressViews()
    }

    private fun updateFlashLabel() {
        flashButton.text = when (flashMode) {
            ImageCapture.FLASH_MODE_ON -> s.flashOn
            ImageCapture.FLASH_MODE_AUTO -> s.flashAuto
            else -> s.flashOff
        }
    }

    private fun cycleFlash() {
        flashMode = when (flashMode) {
            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
            else -> ImageCapture.FLASH_MODE_OFF
        }
        imageCapture?.flashMode = flashMode
        updateFlashLabel()
    }

    // ---------- Address / remark state ----------

    private fun isFixedActive(): Boolean =
        prefs.locationMode == LocationMode.FIXED && prefs.fixedAddress.isNotBlank()

    private fun updateLocationChrome() {
        if (isFixedActive()) {
            gpsStatusText.text = s.fixedStatus
            refreshButton.visibility = View.GONE
        } else {
            refreshButton.visibility = View.VISIBLE
            gpsStatusText.text = when {
                currentFix != null -> s.located
                hasLocationPermission() -> s.locating
                else -> s.noFix
            }
        }
    }

    private fun resolveAddress() {
        val fix = currentFix
        addressValue = resolveAddressText(
            mode = prefs.locationMode,
            fixedAddress = prefs.fixedAddress,
            editedText = if (addressEdited) addressValue else null,
            fixLat = fix?.latitude,
            fixLon = fix?.longitude,
            places = prefs.places(),
            lastAddress = prefs.lastAddress,
        )
        updateLocationChrome()
        updateAddressViews()
    }

    private fun updateAddressViews() {
        val display = addressValue.ifBlank { s.addressHint }
        addressText.text = display
        addressText.setTextColor(if (addressValue.isBlank()) Color.GRAY else Color.WHITE)
        // The review screen shows the shutter-frozen address, not the live one.
        val reviewDisplay = captureAddress.ifBlank { s.addressHint }
        reviewAddressText.text = reviewDisplay
        reviewAddressText.setTextColor(if (captureAddress.isBlank()) Color.GRAY else Color.WHITE)
        reviewRemarkText.text = remarkValue.ifBlank { s.remarkHint }
        reviewRemarkText.setTextColor(if (remarkValue.isBlank()) Color.GRAY else Color.WHITE)
    }

    private fun updateOverlayTexts() {
        val now = Date()
        overlay.timeText = DateTimeFmt.timeText(now)
        overlay.dateText = DateTimeFmt.dateText(now, prefs.lang)
        overlay.addressText = addressValue
        overlay.remarkText = remarkValue
        overlay.invalidate()
        updateAddressViews()
    }

    private fun editAddressDialog(review: Boolean) {
        val input = EditText(this).apply {
            setText(if (review) captureAddress else addressValue)
            setSelection(text.length)
            hint = s.addressHint
        }
        AlertDialog.Builder(this)
            .setTitle(s.editAddress)
            .setView(input)
            .setPositiveButton(s.save) { _, _ ->
                val newAddress = input.text.toString().trim()
                if (newAddress.isBlank()) {
                    // Location never clears (archival record): keep the old text.
                    Toast.makeText(this, s.addressRequired, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                addressValue = newAddress
                if (review) captureAddress = newAddress
                if (prefs.locationMode == LocationMode.FIXED) {
                    prefs.fixedAddress = addressValue
                } else {
                    addressEdited = true
                    prefs.lastAddress = addressValue
                }
                updateOverlayTexts()
                if (review) renderReviewPreview()
            }
            .setNegativeButton(s.cancel, null)
            .show()
    }

    private fun editRemarkDialog() {
        val input = EditText(this).apply {
            setText(remarkValue)
            setSelection(text.length)
            hint = s.remarkHint
        }
        // Tag chips so a remark can be picked with one tap after capture too.
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        wrap.addView(input)
        val chipsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (tag in prefs.tags()) {
            val chip = TextView(this).apply {
                text = tag
                textSize = 14f
                setPadding(dp(14), dp(7), dp(14), dp(7))
                background = roundedBg(Color.argb(40, 0, 0, 0), 18)
                setOnClickListener {
                    input.setText(tag)
                    input.setSelection(tag.length)
                }
            }
            chipsRow.addView(
                chip,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    rightMargin = dp(8)
                    topMargin = dp(8)
                },
            )
        }
        wrap.addView(chipsRow)
        AlertDialog.Builder(this)
            .setTitle(s.editRemark)
            .setView(wrap)
            .setPositiveButton(s.save) { _, _ ->
                remarkValue = input.text.toString().trim()
                remarkEdit.setText(remarkValue)
                updateOverlayTexts()
                renderReviewPreview()
            }
            .setNegativeButton(s.cancel, null)
            .show()
    }

    private fun rebuildTags() {
        tagsRow.removeAllViews()
        for (tag in prefs.tags()) {
            val chip = TextView(this).apply {
                text = tag
                setTextColor(Color.WHITE)
                textSize = 14f
                setPadding(dp(14), dp(7), dp(14), dp(7))
                background = roundedBg(Color.argb(90, 255, 255, 255), 18)
                setOnClickListener {
                    remarkEdit.setText(tag)
                    remarkEdit.setSelection(tag.length)
                }
                setOnLongClickListener {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle(s.deleteTagTitle)
                        .setMessage(s.deleteTagMsg(tag))
                        .setPositiveButton(s.delete) { _, _ ->
                            prefs.removeTag(tag)
                            rebuildTags()
                        }
                        .setNegativeButton(s.cancel, null)
                        .show()
                    true
                }
            }
            tagsRow.addView(
                chip,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    rightMargin = dp(8)
                    topMargin = dp(6)
                    bottomMargin = dp(6)
                },
            )
        }
    }

    private fun addTagDialog() {
        val input = EditText(this)
        AlertDialog.Builder(this)
            .setTitle(s.addTagTitle)
            .setView(input)
            .setPositiveButton(s.save) { _, _ ->
                prefs.addTag(input.text.toString())
                rebuildTags()
            }
            .setNegativeButton(s.cancel, null)
            .show()
    }

    private fun showSettingsDialog() {
        var mode = prefs.locationMode
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        container.addView(TextView(this).apply {
            text = s.locationModeLabel
            textSize = 16f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        val fixedEdit = EditText(this).apply {
            setText(prefs.fixedAddress)
            hint = s.fixedAddressHint
            isEnabled = mode == LocationMode.FIXED
        }
        // RadioButtons need real IDs: RadioGroup tracks the checked button by
        // ID, and with NO_ID on both, exclusivity breaks (both look checked
        // and tapping does not switch). Assign IDs and drive state via check().
        val autoId = View.generateViewId()
        val fixedId = View.generateViewId()
        val radioGroup = android.widget.RadioGroup(this).apply { orientation = LinearLayout.VERTICAL }
        val autoRadio = android.widget.RadioButton(this).apply {
            id = autoId
            text = s.locationAuto
        }
        val fixedRadio = android.widget.RadioButton(this).apply {
            id = fixedId
            text = s.locationFixed
        }
        radioGroup.addView(autoRadio)
        radioGroup.addView(fixedRadio)
        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == fixedId) {
                mode = LocationMode.FIXED
                fixedEdit.isEnabled = true
                if (fixedEdit.text.isNullOrBlank() && addressValue.isNotBlank()) {
                    fixedEdit.setText(addressValue)
                }
            } else {
                mode = LocationMode.AUTO
                fixedEdit.isEnabled = false
            }
        }
        radioGroup.check(if (mode == LocationMode.FIXED) fixedId else autoId)
        container.addView(radioGroup)
        container.addView(TextView(this).apply {
            text = s.fixedAddressLabel
            setPadding(0, dp(8), 0, 0)
        })
        container.addView(fixedEdit)

        container.addView(TextView(this).apply {
            text = s.placesTitle
            textSize = 16f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(14), 0, 0)
        })
        val places = prefs.places()
        if (places.isEmpty()) {
            container.addView(TextView(this).apply { text = s.placesEmpty })
        } else {
            val fix = currentFix
            for (place in places.sortedByDescending { it.updatedAtMs }) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(6), 0, dp(6))
                }
                val label = TextView(this).apply {
                    val dist = fix?.let {
                        val m = Geo.haversineMeters(it.latitude, it.longitude, place.lat, place.lon)
                        if (m < 1000) " (${m.toInt()} m)" else " (${String.format(java.util.Locale.US, "%.1f", m / 1000)} km)"
                    } ?: ""
                    text = place.address + dist
                }
                row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(smallButton {
                    if (mode == LocationMode.FIXED) {
                        fixedEdit.setText(place.address)
                    } else {
                        addressValue = place.address
                        addressEdited = true
                        prefs.lastAddress = place.address
                        updateOverlayTexts()
                    }
                }.apply { text = s.use; setTextColor(Color.BLACK) })
                row.addView(smallButton {
                    prefs.savePlaces(prefs.places().filterNot { it === place || (it.lat == place.lat && it.lon == place.lon && it.address == place.address) })
                    container.removeView(row)
                }.apply { text = s.delete; setTextColor(Color.BLACK) })
                container.addView(row)
            }
        }
        container.addView(TextView(this).apply {
            text = s.aboutTitle
            textSize = 16f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(14), 0, 0)
        })
        val versionName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        }.getOrDefault("")
        container.addView(TextView(this).apply {
            text = s.aboutBody("v$versionName")
            setPadding(0, dp(4), 0, dp(4))
        })
        container.addView(TextView(this).apply {
            text = s.wechatLine
            textSize = 16f
            setPadding(0, dp(6), 0, dp(6))
            setOnClickListener {
                val cm = getSystemService(android.content.ClipboardManager::class.java)
                cm.setPrimaryClip(android.content.ClipData.newPlainText("wechat", "danny441882"))
                Toast.makeText(this@MainActivity, s.wechatCopied, Toast.LENGTH_SHORT).show()
            }
        })
        container.addView(android.widget.ImageView(this).apply {
            setImageResource(R.drawable.wechat_qr)
            adjustViewBounds = true
            layoutParams = LinearLayout.LayoutParams(dp(180), dp(180)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
        })
        container.addView(TextView(this).apply {
            text = s.wechatScanHint
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(2), 0, dp(6))
        })
        val scroll = ScrollView(this).apply { addView(container) }
        val dialog = AlertDialog.Builder(this)
            .setTitle(s.settingsTitle)
            .setView(scroll)
            .setPositiveButton(s.save, null)
            .setNegativeButton(s.cancel, null)
            .show()
        // Validate before closing: FIXED with blank text would silently fall
        // back to GPS, which breaks the "location never changes" promise.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val fixedText = fixedEdit.text.toString().trim()
            if (mode == LocationMode.FIXED && fixedText.isBlank()) {
                Toast.makeText(this, s.addressRequired, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            prefs.locationMode = mode
            prefs.fixedAddress = fixedText
            if (mode == LocationMode.FIXED) addressEdited = false
            resolveAddress()
            updateOverlayTexts()
            dialog.dismiss()
        }
    }

    // ---------- Camera ----------

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun requestMissingPermissions() {
        val needed = mutableListOf<String>()
        if (!hasCameraPermission()) needed += Manifest.permission.CAMERA
        if (!hasLocationPermission()) {
            needed += Manifest.permission.ACCESS_FINE_LOCATION
            needed += Manifest.permission.ACCESS_COARSE_LOCATION
        }
        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), 1001)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (hasCameraPermission()) {
            deniedPanel.visibility = View.GONE
            startCamera()
        }
        if (hasLocationPermission()) {
            gpsStatusText.text = s.locating
            locationHelper.start()
        } else {
            gpsStatusText.text = s.noFix
        }
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setFlashMode(flashMode)
                .setTargetRotation(previewView.display?.rotation ?: android.view.Surface.ROTATION_0)
                .build()
            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            try {
                provider.unbindAll()
                camera = provider.bindToLifecycle(this, selector, preview, imageCapture)
            } catch (e: Exception) {
                Toast.makeText(this, s.captureFailed, Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun tapToFocus(x: Float, y: Float) {
        val cam = camera ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
        ).build()
        cam.cameraControl.startFocusAndMetering(action)
    }

    private fun takePhoto() {
        val capture = imageCapture ?: return
        captureDate = Date()
        captureFix = currentFix
        captureAddress = addressValue
        val file = File(cacheDir, "capture_${System.currentTimeMillis()}.jpg")
        val options = ImageCapture.OutputFileOptions.Builder(file).build()
        capture.takePicture(
            options,
            cameraExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    ioExecutor.execute {
                        val bitmap = decodeRotated(file)
                        runOnUiThread {
                            if (bitmap == null) {
                                Toast.makeText(this@MainActivity, s.captureFailed, Toast.LENGTH_SHORT).show()
                            } else {
                                capturedBitmap = bitmap
                                capturedFile = file
                                showReview()
                            }
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, s.captureFailed, Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    private fun decodeRotated(file: File): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            var w = bounds.outWidth
            var h = bounds.outHeight
            while (maxOf(w, h) / sample > 4096) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            val rotation = ExifInterface(file).rotationDegrees
            if (rotation == 0) {
                decoded
            } else {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (rotated !== decoded) decoded.recycle()
                rotated
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun showReview() {
        cameraContainer.visibility = View.GONE
        reviewContainer.visibility = View.VISIBLE
        renderReviewPreview()
    }

    private fun showCamera() {
        reviewContainer.visibility = View.GONE
        cameraContainer.visibility = View.VISIBLE
        capturedBitmap?.recycle()
        capturedBitmap = null
        capturedFile?.delete()
        capturedFile = null
        resolveAddress()
        updateOverlayTexts()
    }

    private fun renderReviewPreview() {
        val bitmap = capturedBitmap ?: return
        ioExecutor.execute {
            val preview = WatermarkRenderer.renderPreview(
                bitmap, 1440,
                DateTimeFmt.timeText(captureDate),
                DateTimeFmt.dateText(captureDate, prefs.lang),
                captureAddress, remarkValue,
            )
            runOnUiThread {
                if (reviewContainer.visibility == View.VISIBLE) {
                    reviewImage.setImageBitmap(preview)
                    updateAddressViews()
                }
            }
        }
    }

    // ---------- Save ----------

    private fun savePhoto() {
        val bitmap = capturedBitmap ?: return
        if (saving) return
        saving = true
        saveButton.isEnabled = false
        retakeButton.isEnabled = false
        saveProgress.visibility = View.VISIBLE
        val date = captureDate
        val address = captureAddress
        val remark = remarkValue
        val fix = captureFix
        ioExecutor.execute {
            val ok = try {
                val burned = WatermarkRenderer.burnInto(
                    bitmap,
                    DateTimeFmt.timeText(date),
                    DateTimeFmt.dateText(date, prefs.lang),
                    address, remark,
                )
                val outFile = File(cacheDir, "out_${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { out ->
                    burned.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                burned.recycle()
                // EXIF: capture time + GPS when available.
                runCatching {
                    val exif = ExifInterface(outFile)
                    exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, DateTimeFmt.exifDateTime(date))
                    exif.setAttribute(ExifInterface.TAG_DATETIME, DateTimeFmt.exifDateTime(date))
                    if (fix != null) exif.setLatLong(fix.latitude, fix.longitude)
                    exif.saveAttributes()
                }
                val saved = insertIntoMediaStore(outFile, date)
                outFile.delete()
                saved
            } catch (e: Exception) {
                false
            }
            runOnUiThread {
                saving = false
                saveButton.isEnabled = true
                retakeButton.isEnabled = true
                saveProgress.visibility = View.GONE
                if (ok) {
                    if (prefs.locationMode == LocationMode.AUTO) {
                        // Only a real address text may be remembered: a coords
                        // string is a position, not an address, and must never
                        // become a saved place or the "last address" fallback.
                        if (address.isNotBlank() && !Geo.isCoordsLike(address)) {
                            if (fix != null) {
                                prefs.savePlaces(
                                    Geo.upsertPlace(prefs.places(), fix.latitude, fix.longitude, address, System.currentTimeMillis()),
                                )
                            }
                            prefs.lastAddress = address
                        }
                    }
                    Toast.makeText(this, s.saved, Toast.LENGTH_LONG).show()
                    showCamera()
                } else {
                    Toast.makeText(this, s.saveFailed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun insertIntoMediaStore(file: File, date: Date): Boolean {
        val name = DateTimeFmt.fileName(date)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/My Watermark Photo")
                put(MediaStore.Images.Media.IS_PENDING, 1)
                put(MediaStore.Images.Media.DATE_TAKEN, date.time)
            }
            val uri: Uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            try {
                contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                } ?: return false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                contentResolver.update(uri, values, null, null)
                true
            } catch (e: Exception) {
                runCatching { contentResolver.delete(uri, null, null) }
                false
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
                "My Watermark Photo",
            )
            if (!dir.exists()) dir.mkdirs()
            val dest = File(dir, name)
            try {
                file.copyTo(dest, overwrite = true)
                MediaScannerConnection.scanFile(this, arrayOf(dest.absolutePath), arrayOf("image/jpeg"), null)
                true
            } catch (e: Exception) {
                false
            }
        }
    }
}

class WatermarkOverlayView(context: android.content.Context) : View(context) {
    var timeText: String = ""
    var dateText: String = ""
    var addressText: String = ""
    var remarkText: String = ""

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        WatermarkRenderer.drawWatermark(
            canvas, width.toFloat(), height.toFloat(),
            timeText, dateText, addressText, remarkText,
        )
    }
}
