package com.luminus.dsuloaderres

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.content.res.Configuration
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.shape.ShapeAppearanceModel
import com.luminus.dsuloaderres.config.SizeConfiguration
import com.luminus.dsuloaderres.image.GsiImage
import com.luminus.dsuloaderres.image.GsiImageInspector
import com.luminus.dsuloaderres.image.ImageInspection
import com.luminus.dsuloaderres.install.InstallCommand
import com.luminus.dsuloaderres.install.InstallMode
import com.luminus.dsuloaderres.localization.AppLanguage
import com.luminus.dsuloaderres.localization.AppText
import com.luminus.dsuloaderres.localization.LanguageResolver
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPOutputStream

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()

    private lateinit var imageName: TextView
    private lateinit var imageDetails: TextView
    private lateinit var sizeHelp: TextView
    private lateinit var sizeStatus: TextView
    private lateinit var systemSizeInput: EditText
    private lateinit var userdataSizeInput: EditText
    private lateinit var modeGroup: RadioGroup
    private lateinit var rootStatus: TextView
    private lateinit var rootPermissionButton: MaterialButton
    private lateinit var commandCard: MaterialCardView
    private lateinit var commandText: TextView
    private lateinit var chooseButton: MaterialButton
    private lateinit var startButton: MaterialButton
    private lateinit var progressStatus: TextView
    private lateinit var text: AppText

    private var preparedImage: File? = null
    private var systemImageBytes: Long? = null
    private var rootDetected = false
    private var rootGranted = false
    private var checkingRoot = true
    private var updatingFields = false
    private var installMode = InstallMode.ADB

    private val colorSurface by lazy { m3Color("colorSurface") }
    private val colorOnSurface by lazy { m3Color("colorOnSurface") }
    private val colorOnSurfaceVariant by lazy { m3Color("colorOnSurfaceVariant") }
    private val colorPrimary by lazy { m3Color("colorPrimary") }
    private val colorOnPrimary by lazy { m3Color("colorOnPrimary") }
    private val colorPrimaryContainer by lazy { m3Color("colorPrimaryContainer") }
    private val colorOnPrimaryContainer by lazy { m3Color("colorOnPrimaryContainer") }
    private val colorSurfaceContainer by lazy { m3Color("colorSurfaceContainer") }
    private val colorSurfaceContainerHigh by lazy { m3Color("colorSurfaceContainerHigh") }
    private val colorSurfaceContainerLow by lazy { m3Color("colorSurfaceContainerLow") }
    private val colorOutlineVariant by lazy { m3Color("colorOutlineVariant") }
    private val colorSecondaryContainer by lazy { m3Color("colorSecondaryContainer") }
    private val colorOnSecondaryContainer by lazy { m3Color("colorOnSecondaryContainer") }
    private val colorError by lazy { m3Color("colorError") }

    override fun attachBaseContext(newBase: Context) {
        val mode = newBase.getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_THEME, THEME_SYSTEM)
        if (mode == THEME_SYSTEM || mode == null) {
            super.attachBaseContext(newBase)
            return
        }
        val configuration = Configuration(newBase.resources.configuration)
        val night = if (mode == THEME_DARK) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    private fun showThemeDialog() {
        val modes = arrayOf(THEME_DARK, THEME_SYSTEM, THEME_LIGHT)
        val labels = arrayOf(text.get("dark_mode"), text.get("system_default"), text.get("light_mode"))
        val found = modes.indexOf(currentThemeMode())
        val current = if (found >= 0) found else 1
        showSelectionDialog(text.get("theme_title"), labels, current) { which ->
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_THEME, modes[which])
                .apply()
            recreate()
        }
    }

    private fun showSelectionDialog(
        title: String,
        labels: Array<String>,
        selectedIndex: Int,
        onSelected: (Int) -> Unit
    ) {
        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = labels.size

            override fun getItem(position: Int): Any = labels[position]

            override fun getItemId(position: Int): Long = position.toLong()

            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val row = convertView as? LinearLayout ?: LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(20), dp(14), dp(20), dp(14))
                    val attrs = obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
                    background = attrs.getDrawable(0)
                    attrs.recycle()
                    addView(TextView(this@MainActivity), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(ImageView(this@MainActivity), LinearLayout.LayoutParams(dp(22), dp(22)))
                }

                val label = row.getChildAt(0) as TextView
                label.text = labels[position]
                label.textSize = 16f
                label.setTextColor(if (position == selectedIndex) colorPrimary else colorOnSurface)

                val check = row.getChildAt(1) as ImageView
                check.setImageResource(R.drawable.ic_check)
                check.imageTintList = android.content.res.ColorStateList.valueOf(colorPrimary)
                check.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                check.visibility = if (position == selectedIndex) View.VISIBLE else View.INVISIBLE
                return row
            }
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setAdapter(adapter) { dialog, which ->
                dialog.dismiss()
                if (which != selectedIndex) onSelected(which)
            }
            .setNegativeButton(text.get("cancel"), null)
            .show()
    }

    private fun currentThemeMode(): String =
        getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM

    private fun themeButton() = ImageButton(this).apply {
        val light = isLightTheme()
        setImageResource(if (light) R.drawable.ic_daynight else R.drawable.ic_night)
        imageTintList = android.content.res.ColorStateList.valueOf(colorOnSurface)
        contentDescription = text.get("theme_title")
        scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        setPadding(dp(12), dp(12), dp(12), dp(12))
        val attrs = obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackgroundBorderless))
        background = attrs.getDrawable(0)
        attrs.recycle()
        setOnClickListener { showThemeDialog() }
    }

    private fun languageButton() = ImageButton(this).apply {
        setImageResource(R.drawable.ic_language)
        imageTintList = android.content.res.ColorStateList.valueOf(colorOnSurface)
        contentDescription = text.get("language_title")
        scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        setPadding(dp(12), dp(12), dp(12), dp(12))
        val attrs = obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackgroundBorderless))
        background = attrs.getDrawable(0)
        attrs.recycle()
        setOnClickListener { showLanguageDialog() }
    }

    private fun showLanguageDialog() {
        val options = arrayOf(
            AppLanguage.AUTO.preferenceValue to text.get("language_auto"),
            AppLanguage.PORTUGUESE.preferenceValue to text.get("language_pt"),
            AppLanguage.ENGLISH.preferenceValue to text.get("language_en"),
            AppLanguage.SPANISH.preferenceValue to text.get("language_es"),
            AppLanguage.INDONESIAN.preferenceValue to text.get("language_id"),
        )
        val saved = languagePreference()
        val found = options.indexOfFirst { it.first == saved }
        val selected = if (found >= 0) found else 0
        showSelectionDialog(
            text.get("language_title"),
            options.map { it.second }.toTypedArray(),
            selected
        ) { which ->
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_LANGUAGE, options[which].first)
                .apply()
            recreate()
        }
    }

    private fun languagePreference(): String =
        getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(KEY_LANGUAGE, AppLanguage.AUTO.preferenceValue)
            ?: AppLanguage.AUTO.preferenceValue

    private fun resolvedLanguage(): String = LanguageResolver.resolve(languagePreference())

    override fun onCreate(savedInstanceState: Bundle?) {
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)

        window.statusBarColor = colorSurface
        window.navigationBarColor = colorSurface
        val light = isLightTheme()
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            (if (light) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0)

        text = AppText(resolvedLanguage())
        buildScreen()
        updateSizes()
        detectRoot()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { setBackgroundColor(colorSurface) }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(32))
        }
        scroll.addView(page)

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(LogoView(this), LinearLayout.LayoutParams(dp(56), dp(56)))
        top.addView(View(this), LinearLayout.LayoutParams(0, dp(1), 1f))
        top.addView(themeButton(), LinearLayout.LayoutParams(dp(48), dp(48)))
        top.addView(languageButton(), LinearLayout.LayoutParams(dp(48), dp(48)))
        page.addView(top)

        val headlineLine1 = text.get("headline_line1")
        val accent = text.get("headline_line2")
        val headline = SpannableStringBuilder(headlineLine1).append("\n").append(accent)
        val accentStart = headlineLine1.length + 1
        headline.setSpan(
            ForegroundColorSpan(colorPrimary),
            accentStart,
            accentStart + accent.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        page.addView(label("", 32f, colorOnSurface, bold = true).apply {
            setText(headline)
            setPadding(0, dp(32), 0, dp(14))
        })
        page.addView(label(
            text.get("intro"),
            15f, colorOnSurfaceVariant
        ).apply {
            setPadding(0, 0, 0, dp(28))
        })

        val statusCard = card(container = colorPrimaryContainer, stroke = 0)
        statusCard.addContent(sectionLabel(text.get("selected_image")))
        imageName = label(text.get("no_image"), 20f, colorOnPrimaryContainer, bold = true).apply {
            setPadding(0, dp(10), 0, dp(12))
        }
        statusCard.addContent(imageName)
        imageDetails = label(text.get("choose_hint"), 14f, colorOnPrimaryContainer).apply {
            alpha = 0.86f
        }
        statusCard.addContent(imageDetails)
        page.addView(statusCard)

        chooseButton = primaryButton(text.get("choose_image")) { selectImage() }
        page.addView(chooseButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16); bottomMargin = dp(18) })

        val sizeCard = card(container = colorSurfaceContainerLow, stroke = 1)
        sizeCard.addContent(sectionLabel(text.get("sizes_title")))
        systemSizeInput = sizeInput(text.get("system_size"))
        userdataSizeInput = sizeInput(text.get("userdata_size")).apply { setText("8") }
        sizeCard.addContent(systemSizeInput, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        sizeCard.addContent(userdataSizeInput, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        sizeHelp = label(text.get("size_waiting"), 12f, colorOnSurfaceVariant).apply {
            setPadding(0, dp(14), 0, 0)
            
        }
        sizeCard.addContent(sizeHelp)
        sizeStatus = label("", 12f, colorOnSurfaceVariant).apply {
            setPadding(0, dp(10), 0, 0)
            
        }
        sizeCard.addContent(sizeStatus)
        page.addView(sizeCard)

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = updateSizes()
            override fun afterTextChanged(s: Editable?) = Unit
        }
        systemSizeInput.addTextChangedListener(watcher)
        userdataSizeInput.addTextChangedListener(watcher)

        val modeCard = card(container = colorSurfaceContainerLow, stroke = 1)
        modeCard.addContent(sectionLabel(text.get("install_mode")))
        modeGroup = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL; setPadding(0, dp(8), 0, 0) }
        val adbRadio = radio(text.get("mode_adb"), MODE_ADB_ID)
        val rootRadio = radio(text.get("mode_root"), MODE_ROOT_ID)
        modeGroup.addView(adbRadio)
        modeGroup.addView(rootRadio)
        modeGroup.check(MODE_ADB_ID)
        modeGroup.setOnCheckedChangeListener { _, checkedId ->
            installMode = if (checkedId == MODE_ROOT_ID) InstallMode.ROOT else InstallMode.ADB
            updateInstallMode()
        }
        modeCard.addContent(modeGroup)
        rootStatus = label(text.get("root_status_checking"), 12f, colorOnSurfaceVariant).apply {
            setPadding(0, dp(6), 0, dp(4))
            
        }
        modeCard.addContent(rootStatus)
        rootPermissionButton = tonalButton(text.get("request_root")) { requestRootPermission() }
        modeCard.addContent(rootPermissionButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        modeCard.addContent(label(text.get("adb_help"), 12f, colorOnSurfaceVariant).apply {
            setPadding(0, dp(12), 0, 0); 
        })
        modeCard.addContent(label(text.get("root_help"), 12f, colorOnSurfaceVariant).apply {
            setPadding(0, dp(6), 0, 0); 
        })
        page.addView(modeCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })

        val stepsCard = card(container = colorSurfaceContainerLow, stroke = 1)
        stepsCard.addContent(sectionLabel(text.get("steps")))
        stepsCard.addContent(stepRow("1", text.get("step_validate"), text.get("step_validate_detail")))
        stepsCard.addContent(stepRow("2", text.get("step_configure"), text.get("step_configure_detail")))
        stepsCard.addContent(stepRow("3", text.get("step_install"), text.get("step_install_detail")))
        page.addView(stepsCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })

        val warningCard = card(container = colorSurfaceContainer, stroke = 0)
        warningCard.addContent(sectionLabel(text.get("about_warning")))
        warningCard.addContent(label(text.get("temporary_warning"), 13f, colorOnSurfaceVariant).apply {
            setPadding(0, dp(10), 0, 0); 
        })
        warningCard.addContent(label(text.get("backup_warning"), 13f, colorOnSurfaceVariant).apply {
            setPadding(0, dp(10), 0, 0); 
        })
        warningCard.addContent(label(text.get("risk_warning"), 13f, colorOnSurfaceVariant).apply {
            setPadding(0, dp(10), 0, 0); 
        })
        page.addView(warningCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })

        startButton = primaryButton(text.get("start_dsu")) { startDsu() }
        page.addView(startButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(18); bottomMargin = dp(8) })
        progressStatus = label("", 13f, colorOnSurfaceVariant).apply {  }
        page.addView(progressStatus)

        commandCard = card(container = colorSurfaceContainerHigh, stroke = 0).apply { visibility = View.GONE }
        commandCard.addContent(sectionLabel(text.get("command_title")))
        commandText = label("", 12f, colorOnSurface).apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(0, dp(12), 0, dp(14))
            
        }
        commandCard.addContent(commandText)
        val copyButton = tonalButton(text.get("copy_command")) { copyAdbCommand() }
        commandCard.addContent(copyButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        page.addView(commandCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(18) })

        page.addView(label(text.get("made_by"), 12f, colorOnSurfaceVariant).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(28), 0, 0)
        })

        setContentView(scroll)
        updateInstallMode()
    }

    private fun selectImage() {
        commandCard.visibility = View.GONE
        chooseButton.isEnabled = false
        preparedImage = null
        systemImageBytes = null
        progressStatus.text = ""
        imageName.text = text.get("verifying_image")
        imageDetails.text = text.get("reading_image")
        updateSizes()
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/octet-stream", "application/gzip", "application/zip"))
        }
        runCatching { startActivityForResult(intent, REQUEST_SELECT_IMAGE) }
            .onFailure {
                chooseButton.isEnabled = true
                imageName.text = text.get("no_image")
                imageDetails.text = text.get("picker_error")
                progressStatus.text = text.get("picker_error")
                updateSizes()
            }
    }

    @Deprecated("Activity result API kept small for this project")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_SELECT_IMAGE) return
        if (resultCode != RESULT_OK) {
            chooseButton.isEnabled = true
            if (imageName.text == text.get("verifying_image")) {
                imageName.text = text.get("no_image")
                imageDetails.text = text.get("choose_hint")
            }
            updateSizes()
            return
        }
        val uri = data?.data ?: run {
            chooseButton.isEnabled = true
            imageName.text = text.get("no_image")
            imageDetails.text = text.get("choose_hint")
            updateSizes()
            return
        }
        worker.execute {
            val inspection = runCatching { GsiImageInspector(contentResolver).inspect(uri) }
                .getOrElse { ImageInspection.Invalid(ImageInspection.Reason.UNSUPPORTED_FORMAT) }
            val prepared = if (inspection is ImageInspection.Valid && inspection.image.container != GsiImage.Container.DSU_ARCHIVE) {
                runCatching { prepareForAdb(inspection.image) }.getOrNull()
            } else null
            runOnUiThread {
                chooseButton.isEnabled = true
                when (inspection) {
                    is ImageInspection.Invalid -> {
                        preparedImage = null
                        systemImageBytes = null
                        imageName.text = text.get("invalid_image")
                        imageDetails.text = text.get("image_invalid_detail").format(reasonText(inspection.reason))
                        commandCard.visibility = View.GONE
                    }
                    is ImageInspection.Valid -> {
                        systemImageBytes = inspection.image.systemImageSizeBytes
                        preparedImage = prepared?.first
                        imageName.text = inspection.image.displayName
                        imageDetails.text = when {
                            inspection.image.container == GsiImage.Container.DSU_ARCHIVE ->
                                text.get("archive_unsupported")
                            prepared == null -> text.get("prepare_error")
                            else -> "${inspection.image.partitions.joinToString()} · ${containerText(inspection.image.container)}\n${text.get("image_ready")}"
                        }
                        SizeConfiguration.recommendedSystemSize(systemImageBytes ?: 0L)?.let { recommended ->
                            updatingFields = true
                            systemSizeInput.setText(SizeConfiguration.gbFromBytes(recommended))
                            updatingFields = false
                        }
                    }
                }
                updateSizes()
            }
        }
    }

    private fun prepareForAdb(image: GsiImage): Pair<File, Long> {
        require(image.container != GsiImage.Container.DSU_ARCHIVE) { "ZIP archive not supported" }
        val directory = getExternalFilesDir("dsu") ?: filesDir.resolve("dsu")
        if (!directory.exists() && !directory.mkdirs()) error("Storage unavailable")
        val destination = File(directory, "system.raw.gz")
        var rawSize = 0L
        contentResolver.openInputStream(image.source)?.buffered()?.use { input ->
            FileOutputStream(destination).buffered().use { output ->
                when (image.container) {
                    GsiImage.Container.GZIP_IMAGE -> {
                        input.copyTo(output)
                        rawSize = image.systemImageSizeBytes ?: error("Unknown image size")
                    }
                    GsiImage.Container.RAW_IMAGE -> GZIPOutputStream(output).use { gzip ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            rawSize = Math.addExact(rawSize, count.toLong())
                            gzip.write(buffer, 0, count)
                        }
                    }
                    GsiImage.Container.DSU_ARCHIVE -> error("Unsupported ZIP image")
                }
            }
        } ?: error("Could not open image")
        return destination to rawSize
    }

    private fun updateSizes() {
        if (!::sizeStatus.isInitialized || updatingFields) return
        val imageSize = systemImageBytes
        val minimum = imageSize?.let { SizeConfiguration.minimumSystemSize(it) }
        val recommended = imageSize?.let { SizeConfiguration.recommendedSystemSize(it) }
        sizeHelp.text = if (minimum != null && recommended != null) {
            text.get("minimum_system").format(
                SizeConfiguration.gbFromBytes(minimum),
                SizeConfiguration.gbFromBytes(recommended)
            )
        } else {
            text.get("size_waiting")
        }

        val available = availableSpaceBytes()
        val systemBytes = SizeConfiguration.bytesFromGb(systemSizeInput.text.toString())
        val userdataBytes = SizeConfiguration.bytesFromGb(userdataSizeInput.text.toString())
        val validation = SizeConfiguration.validate(systemBytes, userdataBytes, minimum, available)
        val base = text.get("available_space").format(SizeConfiguration.gbFromBytes(available))
        when (validation) {
            is SizeConfiguration.Validation.Invalid -> {
                sizeStatus.text = "$base\n${problemText(validation.problem)}"
                sizeStatus.setTextColor(colorError)
                if (::startButton.isInitialized) startButton.isEnabled = false
            }
            is SizeConfiguration.Validation.Valid -> {
                sizeStatus.text = "$base\n" + text.get("size_valid").format(
                    SizeConfiguration.gbFromBytes(validation.requiredBytes)
                )
                sizeStatus.setTextColor(Color.rgb(28, 124, 80))
                if (::startButton.isInitialized) startButton.isEnabled = preparedImage != null
            }
        }
        updateInstallMode()
        updateCommand()
    }

    private fun problemText(problem: SizeConfiguration.Problem): String = when (problem) {
        SizeConfiguration.Problem.INVALID_SIZE -> text.get("err_invalid_size")
        SizeConfiguration.Problem.IMAGE_SIZE_UNKNOWN -> text.get("err_image_size_unknown")
        SizeConfiguration.Problem.SYSTEM_TOO_SMALL -> text.get("err_system_small")
        SizeConfiguration.Problem.NOT_ENOUGH_SPACE -> text.get("err_not_enough_space")
    }

    private fun availableSpaceBytes(): Long {
        val storageDirectory = getExternalFilesDir("dsu") ?: filesDir
        return storageDirectory.usableSpace.coerceAtLeast(0L)
    }

    private fun updateInstallMode() {
        if (!::rootPermissionButton.isInitialized) return
        val isRootMode = installMode == InstallMode.ROOT
        rootStatus.visibility = if (isRootMode) View.VISIBLE else View.GONE
        rootPermissionButton.visibility = if (isRootMode) View.VISIBLE else View.GONE
        rootStatus.text = when {
            checkingRoot -> text.get("root_status_checking")
            rootGranted -> text.get("root_status_granted")
            rootDetected -> text.get("root_status_unverified")
            else -> text.get("root_status_missing")
        }
        rootStatus.setTextColor(if (rootGranted) Color.rgb(28, 124, 80) else colorOnSurfaceVariant)
        rootPermissionButton.isEnabled = rootDetected && !checkingRoot
        if (::commandCard.isInitialized && ::startButton.isInitialized) {
            commandCard.visibility = if (installMode == InstallMode.ADB && preparedImage != null && startButton.isEnabled) View.VISIBLE else View.GONE
        }
    }

    private fun updateCommand() {
        if (!::commandText.isInitialized) return
        val file = preparedImage ?: return
        val systemBytes = SizeConfiguration.bytesFromGb(systemSizeInput.text.toString()) ?: return
        val userdataBytes = SizeConfiguration.bytesFromGb(userdataSizeInput.text.toString()) ?: return
        commandText.text = InstallCommand.adb(file.absolutePath, systemBytes, userdataBytes)
    }

    private fun detectRoot() {
        checkingRoot = true
        updateInstallMode()
        worker.execute {
            val detectedInPath = try {
                val process = ProcessBuilder("sh", "-c", "command -v su")
                    .redirectErrorStream(true)
                    .start()
                val completed = process.waitFor(5, TimeUnit.SECONDS)
                if (!completed) process.destroyForcibly()
                completed && process.exitValue() == 0
            } catch (_: Exception) {
                false
            }
            val detected = detectedInPath || listOf("/system/bin/su", "/system/xbin/su", "/sbin/su").any { File(it).exists() }
            runOnUiThread {
                rootDetected = detected
                checkingRoot = false
                updateInstallMode()
            }
        }
    }

    private fun requestRootPermission() {
        if (!rootDetected || checkingRoot) return
        rootStatus.text = text.get("root_prompting")
        rootPermissionButton.isEnabled = false
        worker.execute {
            val output = runCatching {
                val process = ProcessBuilder("su", "-c", "id")
                    .redirectErrorStream(true)
                    .start()
                val completed = process.waitFor(60, TimeUnit.SECONDS)
                if (!completed) {
                    process.destroyForcibly()
                    null
                } else {
                    val result = process.inputStream.bufferedReader().use { it.readText() }
                    result to process.exitValue()
                }
            }.getOrNull()
            val granted = output?.let { it.second == 0 && it.first.contains("uid=0") } == true
            runOnUiThread {
                rootGranted = granted
                rootStatus.text = if (granted) text.get("root_status_granted") else text.get("root_status_denied")
                rootStatus.setTextColor(if (granted) Color.rgb(28, 124, 80) else colorError)
                rootPermissionButton.isEnabled = rootDetected
                if (!granted) Toast.makeText(this, text.get("root_status_denied"), Toast.LENGTH_LONG).show()
                updateInstallMode()
            }
        }
    }

    private fun startDsu() {
        if (!startButton.isEnabled || preparedImage == null) return
        if (installMode == InstallMode.ROOT && !rootGranted) {
            if (!rootDetected) {
                progressStatus.text = text.get("root_status_missing")
                Toast.makeText(this, text.get("root_status_missing"), Toast.LENGTH_LONG).show()
            } else {
                progressStatus.text = text.get("root_required")
                requestRootPermission()
            }
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(text.get("confirm_title"))
            .setMessage(text.get("confirm_message"))
            .setNegativeButton(text.get("cancel"), null)
            .setPositiveButton(text.get("continue")) { _, _ ->
                if (installMode == InstallMode.ADB) copyAdbCommand() else installWithRoot()
            }
            .show()
    }

    private fun copyAdbCommand() {
        val command = commandText.text.toString()
        if (command.isBlank()) return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        runCatching {
            clipboard.setPrimaryClip(ClipData.newPlainText("LUMINUS DSU ADB", command))
        }.onSuccess {
            Toast.makeText(this, text.get("copied"), Toast.LENGTH_SHORT).show()
            progressStatus.text = text.get("adb_copied_detail")
        }.onFailure {
            progressStatus.text = text.get("command_error")
            Toast.makeText(this, text.get("command_error"), Toast.LENGTH_SHORT).show()
        }
    }

    private fun installWithRoot() {
        val file = preparedImage ?: return
        val systemBytes = SizeConfiguration.bytesFromGb(systemSizeInput.text.toString()) ?: return
        val userdataBytes = SizeConfiguration.bytesFromGb(userdataSizeInput.text.toString()) ?: return
        progressStatus.text = text.get("root_command_running")
        startButton.isEnabled = false
        worker.execute {
            val result = runCatching {
                val process = ProcessBuilder(*InstallCommand.root(file.absolutePath, systemBytes, userdataBytes))
                    .redirectErrorStream(true)
                    .start()
                val completed = process.waitFor(90, TimeUnit.SECONDS)
                if (!completed) {
                    process.destroyForcibly()
                    error("Timed out")
                }
                val output = process.inputStream.bufferedReader().use { it.readText() }
                if (process.exitValue() != 0) error(output.ifBlank { "exit ${process.exitValue()}" })
                output
            }
            runOnUiThread {
                startButton.isEnabled = true
                result.onSuccess {
                    progressStatus.text = text.get("install_started")
                }.onFailure {
                    val msg = it.message?.takeIf { m -> m.isNotBlank() } ?: text.get("install_unavailable")
                    progressStatus.text = text.get("install_error").format(msg)
                }
                updateSizes()
            }
        }
    }

    private fun sizeInput(hint: String) = EditText(this).apply {
        this.hint = hint
        textSize = 14f
        setTextColor(colorOnSurface)
        setHintTextColor(colorOnSurfaceVariant)
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        setSingleLine(true)
        minHeight = dp(52)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(colorSurface)
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), colorOutlineVariant)
        }
    }

    private fun radio(text: String, idValue: Int) = RadioButton(this).apply {
        id = idValue
        this.text = text
        textSize = 14f
        setTextColor(colorOnSurface)
        buttonTintList = android.content.res.ColorStateList.valueOf(colorPrimary)
        minHeight = dp(44)
        setPadding(dp(8), dp(10), dp(8), dp(10))
    }

    private fun primaryButton(title: String, onClick: () -> Unit) = MaterialButton(this).apply {
        text = title
        isAllCaps = false
        cornerRadius = dp(20)
        insetTop = 0
        insetBottom = 0
        minHeight = dp(52)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        setTextColor(colorOnPrimary)
        setBackgroundColor(colorPrimary)
        setOnClickListener { onClick() }
    }

    private fun tonalButton(title: String, onClick: () -> Unit) = MaterialButton(this).apply {
        text = title
        isAllCaps = false
        cornerRadius = dp(16)
        insetTop = 0
        insetBottom = 0
        minHeight = dp(48)
        setPadding(dp(16), dp(10), dp(16), dp(10))
        setTextColor(colorOnSecondaryContainer)
        setBackgroundColor(colorSecondaryContainer)
        setOnClickListener { onClick() }
    }

    private fun card(container: Int, stroke: Int): MaterialCardView = MaterialCardView(this).apply {
        setCardBackgroundColor(container)
        strokeWidth = if (stroke == 0) 0 else dp(1)
        setStrokeColor(colorOutlineVariant)
        cardElevation = 0f
        shapeAppearanceModel = ShapeAppearanceModel.builder()
            .setAllCornerSizes(RelativeCornerSize(0.12f))
            .build()
        val inner = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        addView(inner)
    }

    private fun MaterialCardView.addContent(child: View) {
        (getChildAt(0) as LinearLayout).addView(child)
    }

    private fun MaterialCardView.addContent(child: View, params: LinearLayout.LayoutParams) {
        (getChildAt(0) as LinearLayout).addView(child, params)
    }

    private fun sectionLabel(value: String) = label(value, 11f, colorOnSurfaceVariant, bold = true).apply {
        letterSpacing = 0.12f
        setPadding(0, 0, 0, dp(10))
    }

    private fun stepRow(number: String, title: String, detail: String) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.TOP
        setPadding(0, dp(18), 0, 0)

        val badge = TextView(this@MainActivity).apply {
            text = number
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(colorOnSecondaryContainer)
            gravity = Gravity.CENTER
            minWidth = dp(28)
            minHeight = dp(28)
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(colorSecondaryContainer)
            }
        }
        addView(badge, LinearLayout.LayoutParams(dp(28), dp(28)))

        val copy = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
            addView(label(title, 15f, colorOnSurface, bold = true))
            addView(label(detail, 13f, colorOnSurfaceVariant).apply {
                setPadding(0, dp(8), 0, 0)
            })
        }
        addView(copy, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setTextColor(color)
        includeFontPadding = true
        setLineSpacing(dp(2).toFloat(), 1.25f)
        minHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size * 1.4f, resources.displayMetrics).toInt() + dp(2)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun reasonText(reason: ImageInspection.Reason): String = when (reason) {
        ImageInspection.Reason.UNSUPPORTED_FORMAT -> text.get("reason_unsupported_format")
        ImageInspection.Reason.EMPTY_FILE -> text.get("reason_empty_file")
        ImageInspection.Reason.INVALID_ARCHIVE -> text.get("reason_invalid_archive")
        ImageInspection.Reason.MISSING_SYSTEM_PARTITION -> text.get("reason_missing_system_partition")
        ImageInspection.Reason.UNSAFE_ARCHIVE_ENTRY -> text.get("reason_unsafe_archive_entry")
    }

    private fun containerText(container: GsiImage.Container): String = when (container) {
        GsiImage.Container.RAW_IMAGE -> text.get("container_raw")
        GsiImage.Container.GZIP_IMAGE -> text.get("container_gzip")
        GsiImage.Container.DSU_ARCHIVE -> text.get("container_dsu")
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun m3Color(name: String): Int {
        val attr = resources.getIdentifier(name, "attr", packageName)
        val fallback = when {
            name == "colorOnPrimary" -> Color.WHITE
            name == "colorOnPrimaryContainer" -> Color.rgb(20, 40, 90)
            name == "colorPrimaryContainer" -> Color.rgb(220, 230, 255)
            name == "colorPrimary" -> Color.rgb(50, 91, 232)
            name == "colorOnSecondaryContainer" -> Color.rgb(25, 35, 60)
            name == "colorSecondaryContainer" -> Color.rgb(220, 230, 245)
            name == "colorOnSurfaceVariant" || name == "colorOutlineVariant" -> Color.rgb(110, 120, 140)
            name == "colorSurfaceContainerHigh" -> Color.rgb(236, 240, 248)
            name == "colorSurfaceContainerLow" -> Color.rgb(248, 250, 253)
            name == "colorSurfaceContainer" -> Color.rgb(242, 245, 250)
            name == "colorSurface" -> Color.rgb(246, 248, 252)
            name == "colorOnSurface" -> Color.rgb(25, 30, 40)
            name == "colorError" -> Color.rgb(179, 38, 30)
            else -> Color.MAGENTA
        }
        if (attr == 0) return fallback
        val typed = TypedValue()
        return if (theme.resolveAttribute(attr, typed, true)) {
            if (typed.resourceId != 0) getColor(typed.resourceId) else typed.data
        } else fallback
    }

    private fun isLightTheme(): Boolean {
        val tv = TypedValue()
        return theme.resolveAttribute(android.R.attr.isLightTheme, tv, true) && tv.data != 0
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    private inner class LogoView(context: Context) : View(context) {
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: android.graphics.Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val bounds = android.graphics.RectF(0f, 0f, w, h)
            paint.color = colorPrimaryContainer
            canvas.drawRoundRect(bounds, dp(18).toFloat(), dp(18).toFloat(), paint)

            paint.color = colorPrimary
            val cx = w * 0.5f
            val cy = h * 0.5f
            val r = w * 0.27f
            val path = android.graphics.Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.86f, cy - r * 0.5f)
                lineTo(cx + r * 0.86f, cy + r * 0.5f)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.86f, cy + r * 0.5f)
                lineTo(cx - r * 0.86f, cy - r * 0.5f)
                close()
            }
            canvas.drawPath(path, paint)

            paint.color = colorOnPrimary
            canvas.drawCircle(cx, cy, r * 0.32f, paint)

            paint.color = colorPrimary
            canvas.drawCircle(cx + r * 0.66f, cy - r * 0.72f, r * 0.16f, paint)
        }
    }

    private companion object {
        const val REQUEST_SELECT_IMAGE = 1001
        const val MODE_ADB_ID = 1002
        const val MODE_ROOT_ID = 1003
        const val PREFS = "luminus_prefs"
        const val KEY_THEME = "theme_mode"
        const val KEY_LANGUAGE = "language"
        const val THEME_DARK = "dark"
        const val THEME_LIGHT = "light"
        const val THEME_SYSTEM = "system"
    }
}
