package com.musicbox.app.source.netease

import com.google.gson.annotations.SerializedName
import com.musicbox.app.model.AlbumSummary
import com.musicbox.app.model.PlaylistSummary
import com.musicbox.app.model.Song
import java.time.Instant
import java.time.ZoneId

/** /eapi/v3/discovery/recommend/songs 的响应。 */
internal data class DailyRecommendRespDto(
    @SerializedName("code") val code: Int = -1,
    @SerializedName("data") val data: DailyRecommendDataDto? = null,
)

internal data class DailyRecommendDataDto(
    @SerializedName("dailySongs") val dailySongs: List<SongDto>? = null,
)

/** /eapi/radio/get 的响应。私人 FM 每次返回一首。 */
internal data class RadioRespDto(
    @SerializedName("code") val code: Int = -1,
    @SerializedName("data") val data: List<RadioSongDto>? = null,
)

internal data class RadioSongDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String? = null,
    @SerializedName("artists") val artists: List<RadioArtistDto>? = null,
    @SerializedName("album") val album: RadioAlbumDto? = null,
    @SerializedName("duration") val durationMs: Long = 0L,
)

internal data class RadioArtistDto(
    @SerializedName("name") val name: String? = null,
)

internal data class RadioAlbumDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("picUrl") val picUrl: String? = null,
)

internal fun RadioSongDto.toSong(providerId: String): Song = Song(
    id = id,
    name = name.orEmpty(),
    artists = artists?.mapNotNull { it.name } ?: emptyList(),
    album = album?.name,
    durationMs = durationMs,
    coverUrl = album?.picUrl,
    providerId = providerId,
)

/** /eapi/user/playlist 的响应。 */
internal data class UserPlaylistRespDto(
    @SerializedName("code") val code: Int = -1,
    @SerializedName("playlist") val playlist: List<PlaylistDto>? = null,
)

internal data class PlaylistDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String? = null,
    @SerializedName("coverImgUrl") val coverUrl: String? = null,
    @SerializedName("trackCount") val trackCount: Int = 0,
    @SerializedName("specialType") val specialType: Int = 0,
)

internal fun PlaylistDto.toSummary(): PlaylistSummary = PlaylistSummary(
    id = id,
    name = name.orEmpty(),
    coverUrl = coverUrl,
    trackCount = trackCount,
    specialType = specialType,
)

/** /eapi/v6/playlist/detail 的响应。 */
internal data class PlaylistDetailRespDto(
    @SerializedName("code") val code: Int = -1,
    @SerializedName("playlist") val playlist: PlaylistDetailDto? = null,
)

internal data class PlaylistDetailDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("coverImgUrl") val coverUrl: String? = null,
    @SerializedName("trackCount") val trackCount: Int = 0,
    @SerializedName("tracks") val tracks: List<SongDto>? = null,
)

/** /eapi/discovery/newAlbum 的响应：新碟上架。 */
internal data class NewAlbumRespDto(
    @SerializedName("code") val code: Int = -1,
    @SerializedName("albums") val albums: List<NewAlbumDto>? = null,
)

internal data class NewAlbumDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String? = null,
    @SerializedName("picUrl") val picUrl: String? = null,
    @SerializedName("publishTime") val publishTime: Long = 0L,
    @SerializedName("size") val size: Int = 0,
    @SerializedName("artist") val artist: AlbumArtistDto? = null,
)

internal data class AlbumArtistDto(
    @SerializedName("name") val name: String? = null,
)

internal fun NewAlbumDto.toSummary(): AlbumSummary = AlbumSummary(
    id = id,
    name = name.orEmpty(),
    coverUrl = picUrl,
    artist = artist?.name.orEmpty(),
    year = publishYear(publishTime),
    trackCount = size,
)

/** 发布时间毫秒 → 年份；字段缺失（<= 0）时返回 0。 */
internal fun publishYear(publishTimeMs: Long): Int =
    if (publishTimeMs <= 0L) {
        0
    } else {
        Instant.ofEpochMilli(publishTimeMs).atZone(ZoneId.systemDefault()).year
    }

/** /eapi/personalized/playlist 的响应：推荐歌单。 */
internal data class RecommendPlaylistRespDto(
    @SerializedName("code") val code: Int = -1,
    @SerializedName("result") val result: List<RecommendPlaylistDto>? = null,
)

internal data class RecommendPlaylistDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String? = null,
    @SerializedName("picUrl") val picUrl: String? = null,
    @SerializedName("playCount") val playCount: Double = 0.0,
    @SerializedName("trackCount") val trackCount: Int = 0,
)

internal fun RecommendPlaylistDto.toSummary(): PlaylistSummary = PlaylistSummary(
    id = id,
    name = name.orEmpty(),
    coverUrl = picUrl,
    trackCount = trackCount,
    playCount = playCount.toLong(),
)

/** /eapi/toplist/detail 的响应：排行榜（飙升榜、新歌榜等，每一项同时是一个歌单）。 */
internal data class ToplistRespDto(
    @SerializedName("code") val code: Int = -1,
    @SerializedName("list") val list: List<ToplistDto>? = null,
)

internal data class ToplistDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String? = null,
    @SerializedName("coverImgUrl") val coverImgUrl: String? = null,
    @SerializedName("trackCount") val trackCount: Int = 0,
    @SerializedName("playCount") val playCount: Double = 0.0,
)

internal fun ToplistDto.toSummary(): PlaylistSummary = PlaylistSummary(
    id = id,
    name = name.orEmpty(),
    coverUrl = coverImgUrl,
    trackCount = trackCount,
    playCount = playCount.toLong(),
)

/** /api/v1/album/{id} 的响应：专辑详情（含曲目）。 */
internal data class AlbumDetailRespDto(
    @SerializedName("code") val code: Int = -1,
    @SerializedName("album") val album: AlbumDetailDto? = null,
    @SerializedName("songs") val songs: List<SongDto>? = null,
)

internal data class AlbumDetailDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("picUrl") val picUrl: String? = null,
    @SerializedName("publishTime") val publishTime: Long = 0L,
    @SerializedName("artist") val artist: AlbumArtistDto? = null,
    @SerializedName("artists") val artists: List<AlbumArtistDto>? = null,
)
