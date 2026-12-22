package com.musicbox.app.data

import com.musicbox.app.model.PlayMode
import com.musicbox.app.ui.theme.SeedSource
import com.musicbox.app.ui.theme.ThemeMode
import com.musicbox.app.ui.theme.ThemeSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 歌词页视觉样式。
 * [Focus]：当前行居中大字高亮、其余行缩小淡出（默认，参考主流播放器）；
 * [Classic]：统一字号列表、当前行仅描色。
 */
enum class LyricStyle(val key: String) {
    Focus("focus"),
    Classic("classic");

    companion object {
        fun fromKey(value: String?): LyricStyle =
            values().firstOrNull { it.key == value } ?: Focus
    }
}

/**
 * 取流音质。level 是网易云取流接口的档位名：
 * standard=128kbps、higher=192kbps、exhigh=320kbps。
 * VIP 曲目会自动降级，不需要额外处理。
 */
enum class AudioQuality(val label: String, val level: String) {
    Standard("标准", "standard"),
    Higher("较高", "higher"),
    Exhigh("极高", "exhigh");

    companion object {
        fun fromKey(value: String?): AudioQuality =
            values().firstOrNull { it.level == value } ?: Exhigh
    }
}

/** 用户偏好。译文/罗马音默认开关在 MI-3 是内存态，本里程碑起持久化。 */
class SettingsRepository(private val store: KeyValueStore) {

    private val _showTranslation = MutableStateFlow(store.getBoolean(KEY_TRANSLATION, true))
    val showTranslation: StateFlow<Boolean> = _showTranslation.asStateFlow()

    private val _showRomaji = MutableStateFlow(store.getBoolean(KEY_ROMAJI, false))
    val showRomaji: StateFlow<Boolean> = _showRomaji.asStateFlow()

    private val _lyricStyle =
        MutableStateFlow(LyricStyle.fromKey(store.getString(KEY_LYRIC_STYLE)))
    val lyricStyle: StateFlow<LyricStyle> = _lyricStyle.asStateFlow()

    /** 歌词正文字号（sp）。默认 26 略大于旧版 23，用户可在设置里再调。 */
    private val _lyricFontSp = MutableStateFlow(
        store.getInt(KEY_LYRIC_FONT_SP, DEFAULT_LYRIC_FONT_SP)
            .coerceIn(MIN_LYRIC_FONT_SP, MAX_LYRIC_FONT_SP),
    )
    val lyricFontSp: StateFlow<Int> = _lyricFontSp.asStateFlow()

    private val _playerStyle =
        MutableStateFlow(PlayerStyle.fromKey(store.getString(KEY_PLAYER_STYLE)))
    val playerStyle: StateFlow<PlayerStyle> = _playerStyle.asStateFlow()

    private val _fallbackBaseUrl = MutableStateFlow(store.getString(KEY_FALLBACK_URL).orEmpty())
    val fallbackBaseUrl: StateFlow<String> = _fallbackBaseUrl.asStateFlow()

    /** 播放模式：顺序 / 单曲循环 / 随机，重启后沿用上次选择。 */
    private val _playMode = MutableStateFlow(PlayMode.fromKey(store.getString(KEY_PLAY_MODE)))
    val playMode: StateFlow<PlayMode> = _playMode.asStateFlow()

    /** 免费听歌模式：开 / 关（关=普通模式，只用网易云官方音源）。 */
    private val _freeSourceEnabled = MutableStateFlow(isFreeSourceEnabledNow())
    val freeSourceEnabled: StateFlow<Boolean> = _freeSourceEnabled.asStateFlow()

    /** 智能过渡：切歌按节拍淡出淡入，默认开启。 */
    private val _smartTransition = MutableStateFlow(isSmartTransitionEnabledNow())
    val smartTransition: StateFlow<Boolean> = _smartTransition.asStateFlow()

    /** 播放倍速，按百分比存（100 = 1.0x）。跨会话沿用。 */
    private val _playbackSpeedPercent =
        MutableStateFlow(store.getInt(KEY_PLAYBACK_SPEED, DEFAULT_SPEED_PERCENT))
    val playbackSpeedPercent: StateFlow<Int> = _playbackSpeedPercent.asStateFlow()

    /** 均衡器：开关 + 低 / 中 / 高三个频段（dB，-6..6）。服务侧按同一份值建效果器。 */
    private val _audioFxEnabled = MutableStateFlow(store.getBoolean(KEY_AUDIO_FX_ENABLED, false))
    val audioFxEnabled: StateFlow<Boolean> = _audioFxEnabled.asStateFlow()

    /** 均衡器五段增益：低频 / 中低 / 中 / 中高 / 高频（dB，-6..6）。 */
    private val _audioFxBands = MutableStateFlow(readAudioFxBands())
    val audioFxBands: StateFlow<List<Int>> = _audioFxBands.asStateFlow()

    /** 用户自己存下的一条曲线；null 表示还没存过。 */
    private val _customAudioFx = MutableStateFlow(readCustomAudioFx())
    val customAudioFx: StateFlow<List<Int>?> = _customAudioFx.asStateFlow()

    /** 取流音质，默认极高（免费歌实测可拿到 320kbps）。 */
    private val _audioQuality =
        MutableStateFlow(AudioQuality.fromKey(store.getString(KEY_STREAM_LEVEL)))
    val audioQuality: StateFlow<AudioQuality> = _audioQuality.asStateFlow()

    /** 主题偏好整包暴露：由若干设置 key 组成，UI 只订阅这一个 flow，接线更简单。 */
    private val _themeSpec = MutableStateFlow(readThemeSpec())
    val themeSpec: StateFlow<ThemeSpec> = _themeSpec.asStateFlow()

    /** 播放页背景偏好整包暴露：类型 + 私有目录素材路径。 */
    private val _backgroundSpec = MutableStateFlow(readBackgroundSpec())
    val backgroundSpec: StateFlow<BackgroundSpec> = _backgroundSpec.asStateFlow()

    private val _backgroundBlur =
        MutableStateFlow(BackgroundBlur.fromKey(store.getString(KEY_BACKGROUND_BLUR)))
    val backgroundBlur: StateFlow<BackgroundBlur> = _backgroundBlur.asStateFlow()

    private val _desktopLyricEnabled =
        MutableStateFlow(store.getBoolean(KEY_DESKTOP_LYRIC_ENABLED, false))
    val desktopLyricEnabled: StateFlow<Boolean> = _desktopLyricEnabled.asStateFlow()

    private val _desktopLyricFontSp =
        MutableStateFlow(store.getInt(KEY_DESKTOP_LYRIC_FONT_SP, DEFAULT_DESKTOP_LYRIC_FONT_SP))
    val desktopLyricFontSp: StateFlow<Int> = _desktopLyricFontSp.asStateFlow()

    private val _desktopLyricColorArgb = MutableStateFlow(
        store.getInt(KEY_DESKTOP_LYRIC_COLOR, DEFAULT_DESKTOP_LYRIC_COLOR),
    )
    val desktopLyricColorArgb: StateFlow<Int> = _desktopLyricColorArgb.asStateFlow()

    /** 首页「最近播放」区块是否展开（眼睛按钮切换），默认展开。 */
    private val _homeHistoryVisible =
        MutableStateFlow(store.getBoolean(KEY_HOME_HISTORY_VISIBLE, true))
    val homeHistoryVisible: StateFlow<Boolean> = _homeHistoryVisible.asStateFlow()

    fun setShowTranslation(value: Boolean) {
        store.putBoolean(KEY_TRANSLATION, value)
        _showTranslation.value = value
    }

    fun setShowRomaji(value: Boolean) {
        store.putBoolean(KEY_ROMAJI, value)
        _showRomaji.value = value
    }

    fun setLyricStyle(value: LyricStyle) {
        store.putString(KEY_LYRIC_STYLE, value.key)
        _lyricStyle.value = value
    }

    fun setLyricFontSp(value: Int) {
        val clamped = value.coerceIn(MIN_LYRIC_FONT_SP, MAX_LYRIC_FONT_SP)
        store.putInt(KEY_LYRIC_FONT_SP, clamped)
        _lyricFontSp.value = clamped
    }

    fun setPlayerStyle(value: PlayerStyle) {
        store.putString(KEY_PLAYER_STYLE, value.key)
        _playerStyle.value = value
    }

    fun setFallbackBaseUrl(value: String) {
        val trimmed = value.trim()
        store.putString(KEY_FALLBACK_URL, trimmed)
        _fallbackBaseUrl.value = trimmed
    }

    fun setFreeSourceEnabled(value: Boolean) {
        store.putBoolean(KEY_FREE_SOURCE, value)
        _freeSourceEnabled.value = value
    }

    fun setPlayMode(value: PlayMode) {
        store.putString(KEY_PLAY_MODE, value.key)
        _playMode.value = value
    }

    fun setSmartTransition(value: Boolean) {
        store.putBoolean(KEY_SMART_TRANSITION, value)
        _smartTransition.value = value
    }

    /**
     * 直接读持久化值。播放服务与界面各自持有 AppContainer，内存里的 StateFlow
     * 不会互相同步，取流侧必须用这个「现读」入口，切换模式才能立刻生效。
     */
    fun isFreeSourceEnabledNow(): Boolean = store.getBoolean(KEY_FREE_SOURCE, false)

    /** 播放服务侧现读「智能过渡」开关，与界面各自持有容器时也能立刻生效。 */
    fun isSmartTransitionEnabledNow(): Boolean = store.getBoolean(KEY_SMART_TRANSITION, true)

    /** 播放服务侧现读倍速，重启服务后仍沿用上次选择。 */
    fun playbackSpeedNow(): Float = store.getInt(KEY_PLAYBACK_SPEED, DEFAULT_SPEED_PERCENT) / 100f

    fun setPlaybackSpeedPercent(percent: Int) {
        val clamped = percent.coerceIn(MIN_SPEED_PERCENT, MAX_SPEED_PERCENT)
        store.putInt(KEY_PLAYBACK_SPEED, clamped)
        _playbackSpeedPercent.value = clamped
    }

    fun setAudioFxEnabled(value: Boolean) {
        store.putBoolean(KEY_AUDIO_FX_ENABLED, value)
        _audioFxEnabled.value = value
    }

    /** [index]：0 低频、1 中低、2 中、3 中高、4 高频；[db] 限制在 ±6 dB。 */
    fun setAudioFxBand(index: Int, db: Int) {
        if (index !in AUDIO_FX_BAND_KEYS.indices) return
        val next = _audioFxBands.value.toMutableList()
        next[index] = db.coerceIn(-6, 6)
        _audioFxBands.value = next
        store.putInt(AUDIO_FX_BAND_KEYS[index], next[index])
    }

    /** 一次写入整条五段曲线（预设 / 自定义曲线）。 */
    fun setAudioFxBands(bands: List<Int>) {
        val next = List(AUDIO_FX_BAND_KEYS.size) { bands.getOrElse(it) { 0 }.coerceIn(-6, 6) }
        _audioFxBands.value = next
        next.forEachIndexed { index, db -> store.putInt(AUDIO_FX_BAND_KEYS[index], db) }
    }

    /** 把当前曲线存成「自定义」预设。 */
    fun saveCustomAudioFx() {
        val bands = _audioFxBands.value
        store.putString(KEY_CUSTOM_AUDIO_FX, bands.joinToString(","))
        _customAudioFx.value = bands
    }

    fun clearCustomAudioFx() {
        store.putString(KEY_CUSTOM_AUDIO_FX, null)
        _customAudioFx.value = null
    }

    fun setAudioQuality(value: AudioQuality) {
        store.putString(KEY_STREAM_LEVEL, value.level)
        _audioQuality.value = value
    }

    /** 取流侧现读音质：播放服务与界面各自持有容器，切换后立即生效。 */
    fun streamLevelNow(): String =
        AudioQuality.fromKey(store.getString(KEY_STREAM_LEVEL)).level

    /** 播放服务现读：服务重建后按上次的音效设置恢复。 */
    fun isAudioFxEnabledNow(): Boolean = store.getBoolean(KEY_AUDIO_FX_ENABLED, false)

    fun audioFxBandsNow(): IntArray = IntArray(AUDIO_FX_BAND_KEYS.size) {
        store.getInt(AUDIO_FX_BAND_KEYS[it], 0).coerceIn(-6, 6)
    }

    fun setThemeMode(mode: ThemeMode) {
        store.putString(KEY_THEME_MODE, mode.key)
        _themeSpec.update { it.copy(mode = mode) }
    }

    fun setSeedSource(source: SeedSource) {
        store.putString(KEY_SEED_SOURCE, source.key)
        _themeSpec.update { it.copy(seedSource = source) }
    }

    fun setFixedSeedArgb(argb: Int) {
        store.putInt(KEY_FIXED_SEED, argb)
        _themeSpec.update { it.copy(fixedSeedArgb = argb) }
    }

    fun setSeparatePlayerTheme(value: Boolean) {
        store.putBoolean(KEY_SEPARATE_PLAYER, value)
        _themeSpec.update { it.copy(separatePlayerTheme = value) }
    }

    fun setPlayerSeedSource(source: SeedSource) {
        store.putString(KEY_PLAYER_SEED_SOURCE, source.key)
        _themeSpec.update { it.copy(playerSeedSource = source) }
    }

    fun setPlayerFixedSeedArgb(argb: Int) {
        store.putInt(KEY_PLAYER_FIXED_SEED, argb)
        _themeSpec.update { it.copy(playerFixedSeedArgb = argb) }
    }

    fun setBackgroundImage(path: String) {
        store.putString(KEY_BACKGROUND_TYPE, BackgroundType.Image.key)
        store.putString(KEY_BACKGROUND_PATH, path)
        _backgroundSpec.value = BackgroundSpec(BackgroundType.Image, path)
    }

    fun setBackgroundVideo(path: String) {
        store.putString(KEY_BACKGROUND_TYPE, BackgroundType.Video.key)
        store.putString(KEY_BACKGROUND_PATH, path)
        _backgroundSpec.value = BackgroundSpec(BackgroundType.Video, path)
    }

    /** 恢复默认：类型回到封面模糊，路径清空。 */
    fun resetBackground() {
        store.putString(KEY_BACKGROUND_TYPE, BackgroundType.Cover.key)
        store.putString(KEY_BACKGROUND_PATH, "")
        _backgroundSpec.value = BackgroundSpec.COVER
    }

    fun setBackgroundBlur(value: BackgroundBlur) {
        store.putString(KEY_BACKGROUND_BLUR, value.key)
        _backgroundBlur.value = value
    }

    fun setDesktopLyricEnabled(value: Boolean) {
        store.putBoolean(KEY_DESKTOP_LYRIC_ENABLED, value)
        _desktopLyricEnabled.value = value
    }

    fun setDesktopLyricFontSp(value: Int) {
        store.putInt(KEY_DESKTOP_LYRIC_FONT_SP, value)
        _desktopLyricFontSp.value = value
    }

    fun setDesktopLyricColorArgb(argb: Int) {
        store.putInt(KEY_DESKTOP_LYRIC_COLOR, argb)
        _desktopLyricColorArgb.value = argb
    }

    fun setHomeHistoryVisible(value: Boolean) {
        store.putBoolean(KEY_HOME_HISTORY_VISIBLE, value)
        _homeHistoryVisible.value = value
    }

    /** 悬浮窗坐标。未设置过时两值均为 [POSITION_UNSET]，由服务侧给默认位置。 */
    fun desktopLyricPosition(): Pair<Int, Int> =
        store.getInt(KEY_DESKTOP_LYRIC_X, POSITION_UNSET) to
            store.getInt(KEY_DESKTOP_LYRIC_Y, POSITION_UNSET)

    fun setDesktopLyricPosition(x: Int, y: Int) {
        store.putInt(KEY_DESKTOP_LYRIC_X, x)
        store.putInt(KEY_DESKTOP_LYRIC_Y, y)
    }

    private fun readAudioFxBands(): List<Int> = List(AUDIO_FX_BAND_KEYS.size) {
        store.getInt(AUDIO_FX_BAND_KEYS[it], 0).coerceIn(-6, 6)
    }

    /** 自定义曲线按「逗号分隔的 dB」存；格式不对就当没存过。 */
    private fun readCustomAudioFx(): List<Int>? {
        val raw = store.getString(KEY_CUSTOM_AUDIO_FX) ?: return null
        val bands = raw.split(",").mapNotNull { it.trim().toIntOrNull() }
        return bands.takeIf { it.size == AUDIO_FX_BAND_KEYS.size }
            ?.map { it.coerceIn(-6, 6) }
    }

    private fun readBackgroundSpec(): BackgroundSpec = BackgroundSpec(
        type = BackgroundType.fromKey(store.getString(KEY_BACKGROUND_TYPE)),
        path = store.getString(KEY_BACKGROUND_PATH).orEmpty().ifBlank { null },
    )

    private fun readThemeSpec(): ThemeSpec = ThemeSpec(
        // 未设置过主题时跟随 ThemeSpec 的默认模式（冷调深色），
        // 而不是 fromKey 的兜底 System——后者会让默认观感随系统浅色跑掉。
        mode = store.getString(KEY_THEME_MODE)?.let(ThemeMode::fromKey) ?: ThemeSpec().mode,
        seedSource = SeedSource.fromKey(store.getString(KEY_SEED_SOURCE)),
        fixedSeedArgb = store.getInt(KEY_FIXED_SEED, ThemeSpec.DEFAULT_SEED_ARGB),
        separatePlayerTheme = store.getBoolean(KEY_SEPARATE_PLAYER, false),
        playerSeedSource = SeedSource.fromKey(store.getString(KEY_PLAYER_SEED_SOURCE)),
        playerFixedSeedArgb = store.getInt(KEY_PLAYER_FIXED_SEED, ThemeSpec.DEFAULT_SEED_ARGB),
    )

    private companion object {
        const val KEY_TRANSLATION = "show_translation"
        const val KEY_ROMAJI = "show_romaji"
        const val KEY_LYRIC_STYLE = "lyric_style"
        const val KEY_LYRIC_FONT_SP = "lyric_font_sp"
        const val KEY_PLAYER_STYLE = "player_style"
        const val KEY_FALLBACK_URL = "fallback_base_url"
        const val KEY_FREE_SOURCE = "free_source_enabled"
        const val KEY_PLAY_MODE = "play_mode"
        const val KEY_SMART_TRANSITION = "smart_transition"
        const val KEY_PLAYBACK_SPEED = "playback_speed_percent"
        const val KEY_AUDIO_FX_ENABLED = "audio_fx_enabled"
        const val KEY_CUSTOM_AUDIO_FX = "audio_fx_custom"
        const val KEY_STREAM_LEVEL = "stream_level"

        /**
         * 五段频率的持久化 key。顺序即 UI 顺序：低频 / 中低 / 中 / 中高 / 高频。
         * 前三段的低频与中频沿用旧 key，老用户的设置不会丢。
         */
        val AUDIO_FX_BAND_KEYS = listOf(
            "audio_fx_low",
            "audio_fx_midlow",
            "audio_fx_mid",
            "audio_fx_midhigh",
            "audio_fx_high",
        )
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_SEED_SOURCE = "seed_source"
        const val KEY_FIXED_SEED = "fixed_seed_argb"
        const val KEY_SEPARATE_PLAYER = "separate_player_theme"
        const val KEY_PLAYER_SEED_SOURCE = "player_seed_source"
        const val KEY_PLAYER_FIXED_SEED = "player_fixed_seed_argb"
        const val KEY_BACKGROUND_TYPE = "background_type"
        const val KEY_BACKGROUND_PATH = "background_path"
        const val KEY_BACKGROUND_BLUR = "background_blur"
        const val KEY_DESKTOP_LYRIC_ENABLED = "desktop_lyric_enabled"
        const val KEY_DESKTOP_LYRIC_FONT_SP = "desktop_lyric_font_sp"
        const val KEY_DESKTOP_LYRIC_COLOR = "desktop_lyric_color_argb"
        const val KEY_DESKTOP_LYRIC_X = "desktop_lyric_x"
        const val KEY_DESKTOP_LYRIC_Y = "desktop_lyric_y"
        const val KEY_HOME_HISTORY_VISIBLE = "home_history_visible"

        /** 桌面歌词默认字号（sp）/ 颜色（白色）/ 坐标未设置哨兵。 */
        const val DEFAULT_DESKTOP_LYRIC_FONT_SP = 20
        const val POSITION_UNSET = Int.MIN_VALUE
        val DEFAULT_DESKTOP_LYRIC_COLOR = 0xFFFFFFFF.toInt()

        /** 歌词页正文字号范围与默认值（sp）。 */
        const val DEFAULT_LYRIC_FONT_SP = 26
        const val MIN_LYRIC_FONT_SP = 16
        const val MAX_LYRIC_FONT_SP = 40

        /** 倍速范围 0.5x–2.0x；默认 1.0x。 */
        const val DEFAULT_SPEED_PERCENT = 100
        const val MIN_SPEED_PERCENT = 50
        const val MAX_SPEED_PERCENT = 200
    }
}
