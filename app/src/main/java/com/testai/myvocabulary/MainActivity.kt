package com.testai.myvocabulary

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import org.json.JSONArray
import java.util.Locale
import kotlin.math.ceil

class MainActivity : AppCompatActivity() {

    private data class VocabularyEntry(
        val word: String,
        val phonetic: String,
        val meaning: String,
        val level: String
    )

    private data class LevelOption(
        val code: String,
        val title: String,
        val displayName: String,
        val accentColor: Int
    )

    private val levelOptions = listOf(
        LevelOption("CET4", "四级", "四级 CET4", R.color.primary_blue),
        LevelOption("CET6", "六级", "六级 CET6", R.color.primary_teal),
        LevelOption("IELTS", "雅思", "雅思 IELTS", R.color.accent_amber),
        LevelOption("TOEFL", "托福", "托福 TOEFL", R.color.accent_rose)
    )

    private val handler = Handler(Looper.getMainLooper())

    private lateinit var rootContainer: View
    private lateinit var homeScreen: View
    private lateinit var learningScreen: View
    private lateinit var settingsScreen: View
    private lateinit var startButton: AppCompatButton
    private lateinit var levelCards: Map<String, MaterialCardView>
    private lateinit var videoTitle: TextView
    private lateinit var learningLevelName: TextView
    private lateinit var wordProgressBar: ProgressBar
    private lateinit var progressPercentText: TextView
    private lateinit var currentWordLabel: TextView
    private lateinit var stepLabel: TextView
    private lateinit var wordText: TextView
    private lateinit var phoneticText: TextView
    private lateinit var meaningText: TextView
    private lateinit var audioStageGroup: View
    private lateinit var meaningStageGroup: View
    private lateinit var ttsStatusIcon: ImageView
    private lateinit var meaningStatusIcon: ImageView
    private lateinit var ttsStatusText: TextView
    private lateinit var learningHintText: TextView
    private lateinit var backHomeButton: View
    private lateinit var settingsButton: View
    private lateinit var settingsBackButton: View
    private lateinit var versionText: TextView
    private lateinit var previousButton: AppCompatButton
    private lateinit var repeatButton: AppCompatButton
    private lateinit var pauseButton: AppCompatButton
    private lateinit var nextButton: AppCompatButton
    private lateinit var autoPlaySettingButton: AppCompatButton
    private lateinit var muteSettingButton: AppCompatButton
    private lateinit var themeBlueButton: AppCompatButton
    private lateinit var themeTealButton: AppCompatButton
    private lateinit var themeWarmButton: AppCompatButton
    private lateinit var fontSizeSettingLabel: TextView
    private lateinit var fontDecreaseButton: AppCompatButton
    private lateinit var fontResetButton: AppCompatButton
    private lateinit var fontIncreaseButton: AppCompatButton

    private var vocabulary = emptyList<VocabularyEntry>()
    private var selectedLevel = "CET4"
    private var allSelectedLevelWords = emptyList<VocabularyEntry>()
    private var selectedLevelWords = emptyList<VocabularyEntry>()
    private var currentGroupWords = emptyList<VocabularyEntry>()
    private var currentGroupIndex = 0
    private var currentWordIndex = 0
    private var textToSpeech: TextToSpeech? = null
    private var isTextToSpeechReady = false
    private var isPaused = false
    private var isMuted = false
    private var isAutoPlayEnabled = true
    private var fontScale = 1.0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        vocabulary = loadVocabulary()
        setupHome()
        setupLearningControls()
        setupSettingsControls()
        initTextToSpeech()
        renderLevelSelection()
    }

    private fun bindViews() {
        rootContainer = findViewById(R.id.rootContainer)
        homeScreen = findViewById(R.id.homeScreen)
        learningScreen = findViewById(R.id.learningScreen)
        settingsScreen = findViewById(R.id.settingsScreen)
        startButton = findViewById(R.id.startButton)
        levelCards = mapOf(
            "CET4" to findViewById(R.id.levelCardCet4),
            "CET6" to findViewById(R.id.levelCardCet6),
            "IELTS" to findViewById(R.id.levelCardIelts),
            "TOEFL" to findViewById(R.id.levelCardToefl)
        )
        videoTitle = findViewById(R.id.videoTitle)
        learningLevelName = findViewById(R.id.learningLevelName)
        wordProgressBar = findViewById(R.id.wordProgressBar)
        progressPercentText = findViewById(R.id.progressPercentText)
        currentWordLabel = findViewById(R.id.currentWordLabel)
        stepLabel = findViewById(R.id.stepLabel)
        wordText = findViewById(R.id.wordText)
        phoneticText = findViewById(R.id.phoneticText)
        meaningText = findViewById(R.id.meaningText)
        audioStageGroup = findViewById(R.id.audioStageGroup)
        meaningStageGroup = findViewById(R.id.meaningStageGroup)
        ttsStatusIcon = findViewById(R.id.ttsStatusIcon)
        meaningStatusIcon = findViewById(R.id.meaningStatusIcon)
        ttsStatusText = findViewById(R.id.ttsStatusText)
        learningHintText = findViewById(R.id.learningHintText)
        backHomeButton = findViewById(R.id.backHomeButton)
        settingsButton = findViewById(R.id.settingsButton)
        settingsBackButton = findViewById(R.id.settingsBackButton)
        versionText = findViewById(R.id.versionText)
        previousButton = findViewById(R.id.previousButton)
        repeatButton = findViewById(R.id.repeatButton)
        pauseButton = findViewById(R.id.pauseButton)
        nextButton = findViewById(R.id.nextButton)
        autoPlaySettingButton = findViewById(R.id.autoPlaySettingButton)
        muteSettingButton = findViewById(R.id.muteSettingButton)
        themeBlueButton = findViewById(R.id.themeBlueButton)
        themeTealButton = findViewById(R.id.themeTealButton)
        themeWarmButton = findViewById(R.id.themeWarmButton)
        fontSizeSettingLabel = findViewById(R.id.fontSizeSettingLabel)
        fontDecreaseButton = findViewById(R.id.fontDecreaseButton)
        fontResetButton = findViewById(R.id.fontResetButton)
        fontIncreaseButton = findViewById(R.id.fontIncreaseButton)
    }

    private fun setupHome() {
        levelCards.forEach { (level, card) ->
            card.setOnClickListener {
                selectedLevel = level
                renderLevelSelection()
            }
        }

        startButton.setOnClickListener {
            startLearning()
        }
    }

    private fun setupLearningControls() {
        backHomeButton.setOnClickListener {
            stopPlayback()
            showHome()
        }

        settingsButton.setOnClickListener {
            isPaused = true
            stopPlayback()
            updatePauseButton()
            showSettings()
        }

        ttsStatusIcon.setOnClickListener {
            toggleMute()
        }

        meaningStatusIcon.setOnClickListener {
            toggleMute()
        }

        previousButton.setOnClickListener {
            goToPreviousGroup()
        }

        repeatButton.setOnClickListener {
            isPaused = false
            updatePauseButton()
            startCurrentWordFlow()
        }

        pauseButton.setOnClickListener {
            togglePause()
        }

        nextButton.setOnClickListener {
            goToNextGroup()
        }
    }

    private fun setupSettingsControls() {
        versionText.text = "MyVocab ${BuildConfig.VERSION_NAME}"
        updateSettingsControls()
        applyFontScale()

        settingsBackButton.setOnClickListener {
            showLearning()
        }

        autoPlaySettingButton.setOnClickListener {
            isAutoPlayEnabled = !isAutoPlayEnabled
            updateSettingsControls()
            if (isAutoPlayEnabled && learningScreen.visibility == View.VISIBLE) {
                startCurrentWordFlow()
            }
        }

        muteSettingButton.setOnClickListener {
            toggleMute()
        }

        themeBlueButton.setOnClickListener {
            rootContainer.setBackgroundResource(R.drawable.bg_app_gradient)
        }

        themeTealButton.setOnClickListener {
            rootContainer.setBackgroundResource(R.drawable.bg_app_gradient_teal)
        }

        themeWarmButton.setOnClickListener {
            rootContainer.setBackgroundResource(R.drawable.bg_app_gradient_warm)
        }

        fontDecreaseButton.setOnClickListener {
            fontScale = (fontScale - 0.1f).coerceAtLeast(0.8f)
            applyFontScale()
        }

        fontResetButton.setOnClickListener {
            fontScale = 1.0f
            applyFontScale()
        }

        fontIncreaseButton.setOnClickListener {
            fontScale = (fontScale + 0.1f).coerceAtMost(1.25f)
            applyFontScale()
        }
    }

    private fun initTextToSpeech() {
        textToSpeech = TextToSpeech(this) { status ->
            isTextToSpeechReady = status == TextToSpeech.SUCCESS
            if (isTextToSpeechReady) {
                textToSpeech?.setSpeechRate(0.92f)
                textToSpeech?.setPitch(1.0f)
                updateSoundIcons()
            } else {
                ttsStatusText.text = "语音引擎初始化失败"
            }
        }
    }

    private fun loadVocabulary(): List<VocabularyEntry> {
        return try {
            val jsonText = assets.open("vocabulary.json").bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            val jsonArray = JSONArray(jsonText)
            val words = mutableListOf<VocabularyEntry>()
            for (index in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(index)
                words.add(
                    VocabularyEntry(
                        word = item.getString("word"),
                        phonetic = item.getString("phonetic"),
                        meaning = item.getString("meaning"),
                        level = item.getString("level")
                    )
                )
            }
            words
        } catch (exception: Exception) {
            Toast.makeText(this, "词库读取失败，请检查本地数据", Toast.LENGTH_LONG).show()
            emptyList()
        }
    }

    private fun renderLevelSelection() {
        levelOptions.forEach { option ->
            val card = levelCards[option.code] ?: return@forEach
            val selected = option.code == selectedLevel
            card.strokeColor = color(if (selected) option.accentColor else R.color.line)
            card.strokeWidth = dp(if (selected) 3 else 1)
            card.cardElevation = dp(if (selected) 5 else 2).toFloat()
            card.setCardBackgroundColor(color(if (selected) R.color.surface_soft else R.color.surface))
        }
    }

    private fun startLearning() {
        allSelectedLevelWords = vocabulary.filter { it.level == selectedLevel }
        if (allSelectedLevelWords.isEmpty()) {
            Toast.makeText(this, "当前等级暂无词汇", Toast.LENGTH_SHORT).show()
            return
        }

        selectedLevelWords = unplayedWordsForSelectedLevel()
        if (selectedLevelWords.isEmpty()) {
            clearPlayedWordsForSelectedLevel()
            selectedLevelWords = allSelectedLevelWords
            Toast.makeText(this, "本等级词汇已学完，已为你开启新一轮", Toast.LENGTH_SHORT).show()
        }

        currentGroupIndex = 0
        currentWordIndex = 0
        currentGroupWords = wordsForGroup(currentGroupIndex)
        isPaused = false
        updatePauseButton()
        showLearning()
        startCurrentWordFlow()
    }

    private fun showHome() {
        homeScreen.visibility = View.VISIBLE
        learningScreen.visibility = View.GONE
        settingsScreen.visibility = View.GONE
        renderLevelSelection()
    }

    private fun showLearning() {
        homeScreen.visibility = View.GONE
        learningScreen.visibility = View.VISIBLE
        settingsScreen.visibility = View.GONE
    }

    private fun showSettings() {
        homeScreen.visibility = View.GONE
        learningScreen.visibility = View.GONE
        settingsScreen.visibility = View.VISIBLE
        updateSettingsControls()
    }

    private fun startCurrentWordFlow() {
        if (currentGroupWords.isEmpty()) return

        stopPlayback()
        isPaused = false
        updatePauseButton()
        renderCurrentWord(showMeaning = false)
        speakCurrentEnglish()

        if (!isAutoPlayEnabled) {
            learningHintText.text = "自动播放已关闭，可在设置中重新开启"
            return
        }

        handler.postDelayed({
            if (isPaused) return@postDelayed
            renderCurrentWord(showMeaning = true)
            speakCurrentMeaning()

            handler.postDelayed({
                if (!isPaused) {
                    moveForwardAutomatically()
                }
            }, NEXT_WORD_DELAY_MS)
        }, MEANING_DELAY_MS)
    }

    private fun renderCurrentWord(showMeaning: Boolean) {
        val entry = currentGroupWords.getOrNull(currentWordIndex) ?: return
        val option = levelOptions.firstOrNull { it.code == selectedLevel }
        markWordAsPlayed(entry)

        videoTitle.text = "视频 ${currentGroupIndex + 1} / ${totalGroupCount()}"
        learningLevelName.text = option?.displayName ?: selectedLevel
        wordProgressBar.max = currentGroupWords.size
        wordProgressBar.progress = currentWordIndex + 1
        progressPercentText.text = "${progressPercent()}%"
        currentWordLabel.text = "当前词汇 ${currentWordIndex + 1} / ${currentGroupWords.size}"
        wordText.text = entry.word
        phoneticText.text = entry.phonetic
        meaningText.text = entry.meaning
        audioStageGroup.visibility = if (showMeaning) View.GONE else View.VISIBLE
        meaningStageGroup.visibility = if (showMeaning) View.VISIBLE else View.GONE
        updateSoundIcons()
        stepLabel.visibility = View.GONE
        ttsStatusText.text = if (isMuted) "静音中" else "自动发音中"
        learningHintText.text = "即将自动切换到下一个词汇"
        learningHintText.setTextColor(color(if (showMeaning) R.color.brand_purple else R.color.muted_text))
        updateNavigationButtons(isCompleted = false)
    }

    private fun speakCurrentEnglish() {
        val entry = currentGroupWords.getOrNull(currentWordIndex) ?: return
        speak(entry.word, Locale.US, "word_${currentGroupIndex}_$currentWordIndex")
    }

    private fun speakCurrentMeaning() {
        val entry = currentGroupWords.getOrNull(currentWordIndex) ?: return
        speak(entry.meaning, Locale.CHINA, "meaning_${currentGroupIndex}_$currentWordIndex")
    }

    private fun speak(text: String, locale: Locale, utteranceId: String) {
        if (isMuted) return

        val engine = textToSpeech
        if (engine == null || !isTextToSpeechReady) {
            ttsStatusText.text = "语音引擎准备中"
            return
        }

        val languageResult = engine.setLanguage(locale)
        if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
            languageResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            ttsStatusText.text = "当前语音引擎不支持该语言"
            return
        }

        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun moveForwardAutomatically() {
        if (isLastWordInSelectedLevel()) {
            completeLearning()
        } else {
            goToNextWord()
        }
    }

    private fun goToNextWord() {
        if (currentGroupWords.isEmpty()) return

        if (isLastWordInSelectedLevel()) {
            completeLearning()
            return
        }

        if (currentWordIndex < currentGroupWords.lastIndex) {
            currentWordIndex += 1
        } else {
            currentGroupIndex += 1
            currentWordIndex = 0
            currentGroupWords = wordsForGroup(currentGroupIndex)
        }

        startCurrentWordFlow()
    }

    private fun goToPreviousGroup() {
        if (currentGroupWords.isEmpty()) return
        if (currentGroupIndex == 0) return

        currentGroupIndex -= 1
        currentWordIndex = 0
        currentGroupWords = wordsForGroup(currentGroupIndex)
        isPaused = false
        updatePauseButton()

        startCurrentWordFlow()
    }

    private fun goToNextGroup() {
        if (currentGroupWords.isEmpty()) return

        if (currentGroupIndex >= totalGroupCount() - 1) {
            completeLearning()
            return
        }

        currentGroupIndex += 1
        currentWordIndex = 0
        currentGroupWords = wordsForGroup(currentGroupIndex)
        isPaused = false
        updatePauseButton()
        startCurrentWordFlow()
    }

    private fun completeLearning() {
        stopPlayback()
        renderCurrentWord(showMeaning = true)
        ttsStatusText.text = "本组词汇已完成"
        updateNavigationButtons(isCompleted = true)
    }

    private fun updateNavigationButtons(isCompleted: Boolean) {
        previousButton.visibility = if (currentGroupIndex == 0) View.GONE else View.VISIBLE
        previousButton.isEnabled = currentGroupIndex > 0
        previousButton.text = "上一组"
        repeatButton.isEnabled = currentGroupWords.isNotEmpty()
        pauseButton.isEnabled = !isCompleted && currentGroupWords.isNotEmpty()
        if (isCompleted) {
            isPaused = false
            updatePauseButton()
        }
        nextButton.isEnabled = !isCompleted
        nextButton.text = if (currentGroupIndex < totalGroupCount() - 1) "下一组" else "完成"
    }

    private fun togglePause() {
        if (currentGroupWords.isEmpty()) return

        if (isPaused) {
            isPaused = false
            updatePauseButton()
            startCurrentWordFlow()
        } else {
            isPaused = true
            stopPlayback()
            updatePauseButton()
            ttsStatusText.text = "已暂停"
            learningHintText.text = "已暂停，点击继续恢复播放"
            learningHintText.setTextColor(color(R.color.muted_text))
        }
    }

    private fun updatePauseButton() {
        pauseButton.text = if (isPaused) "继续" else "暂停"
        val icon = if (isPaused) R.drawable.ic_play else R.drawable.ic_pause
        pauseButton.setCompoundDrawablesWithIntrinsicBounds(0, icon, 0, 0)
    }

    private fun toggleMute() {
        isMuted = !isMuted
        if (isMuted) {
            textToSpeech?.stop()
        }
        updateSoundIcons()
        updateSettingsControls()
        if (audioStageGroup.visibility == View.VISIBLE) {
            ttsStatusText.text = if (isMuted) "静音中" else "自动发音中"
        }
    }

    private fun updateSoundIcons() {
        val alpha = when {
            !isTextToSpeechReady -> 0.45f
            isMuted -> 0.62f
            else -> 1.0f
        }
        ttsStatusIcon.alpha = alpha
        meaningStatusIcon.alpha = alpha
        ttsStatusIcon.setImageResource(if (isMuted) R.drawable.ic_volume_off else R.drawable.ic_wave_blue)
        meaningStatusIcon.setImageResource(if (isMuted) R.drawable.ic_volume_off else R.drawable.ic_volume)
        ttsStatusIcon.contentDescription = if (isMuted) "已静音，点击取消静音" else "朗读中，点击静音"
        meaningStatusIcon.contentDescription = if (isMuted) "已静音，点击取消静音" else "中文发音，点击静音"
    }

    private fun updateSettingsControls() {
        autoPlaySettingButton.text = if (isAutoPlayEnabled) "开启" else "关闭"
        muteSettingButton.text = if (isMuted) "开启" else "关闭"
    }

    private fun applyFontScale() {
        wordText.textSize = 42f * fontScale
        phoneticText.textSize = 21f * fontScale
        meaningText.textSize = 38f * fontScale
        currentWordLabel.textSize = 20f * fontScale
        val label = when {
            fontScale < 0.95f -> "当前：小"
            fontScale > 1.05f -> "当前：大"
            else -> "当前：标准"
        }
        fontSizeSettingLabel.text = label
    }

    private fun stopPlayback() {
        handler.removeCallbacksAndMessages(null)
        textToSpeech?.stop()
    }

    private fun wordsForGroup(groupIndex: Int): List<VocabularyEntry> {
        val startIndex = groupIndex * GROUP_SIZE
        return selectedLevelWords.drop(startIndex).take(GROUP_SIZE)
    }

    private fun totalGroupCount(): Int {
        if (selectedLevelWords.isEmpty()) return 1
        return ceil(selectedLevelWords.size / GROUP_SIZE.toDouble()).toInt().coerceAtLeast(1)
    }

    private fun isLastWordInSelectedLevel(): Boolean {
        if (selectedLevelWords.isEmpty() || currentGroupWords.isEmpty()) return true
        return currentGroupIndex >= totalGroupCount() - 1 &&
            currentWordIndex >= currentGroupWords.lastIndex
    }

    private fun unplayedWordsForSelectedLevel(): List<VocabularyEntry> {
        val playedWords = playedWordsForSelectedLevel()
        return allSelectedLevelWords.filterNot { it.word in playedWords }
    }

    private fun playedWordsForSelectedLevel(): Set<String> {
        return getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .getStringSet(playedWordsKey(), emptySet())
            .orEmpty()
    }

    private fun markWordAsPlayed(entry: VocabularyEntry) {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val updatedWords = prefs.getStringSet(playedWordsKey(), emptySet())
            .orEmpty()
            .toMutableSet()
        if (updatedWords.add(entry.word)) {
            prefs.edit().putStringSet(playedWordsKey(), updatedWords).apply()
        }
    }

    private fun clearPlayedWordsForSelectedLevel() {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .remove(playedWordsKey())
            .apply()
    }

    private fun playedWordsKey(): String {
        return "played_words_$selectedLevel"
    }

    private fun progressPercent(): Int {
        val total = currentGroupWords.size.coerceAtLeast(1)
        return (((currentWordIndex + 1) * 100f) / total).toInt()
    }

    private fun color(colorRes: Int): Int {
        return ContextCompat.getColor(this, colorRes)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onPause() {
        super.onPause()
        stopPlayback()
    }

    override fun onDestroy() {
        stopPlayback()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
    }

    override fun onBackPressed() {
        if (settingsScreen.visibility == View.VISIBLE) {
            if (currentGroupWords.isNotEmpty()) {
                showLearning()
            } else {
                showHome()
            }
        } else if (learningScreen.visibility == View.VISIBLE) {
            stopPlayback()
            showHome()
        } else {
            super.onBackPressed()
        }
    }

    companion object {
        private const val PREFS_NAME = "my_vocabulary_progress"
        private const val GROUP_SIZE = 15
        private const val MEANING_DELAY_MS = 1700L
        private const val NEXT_WORD_DELAY_MS = 3200L
    }
}
