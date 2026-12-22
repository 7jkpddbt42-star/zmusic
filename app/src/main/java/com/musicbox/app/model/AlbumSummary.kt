package com.musicbox.app.model

/**
 * 新碟上架专辑摘要。
 * [year] 为 0 表示发布时间缺失，此时副标题只显示歌手。
 */
data class AlbumSummary(
    val id: Long,
    val name: String,
    val coverUrl: String?,
    val artist: String,
    val year: Int = 0,
    val trackCount: Int = 0,
) {
    /** 卡片下方的粗体信息行，对应 Melodia 专辑卡的「年份 • 语言」。 */
    val metaLine: String
        get() = when {
            year > 0 && artist.isNotBlank() -> "$year • $artist"
            year > 0 -> "$year"
            else -> artist
        }
}
