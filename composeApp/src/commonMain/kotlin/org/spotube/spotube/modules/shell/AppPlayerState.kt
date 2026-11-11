/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.LoopState
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.audioplayer.QueueEntry
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import org.jetbrains.compose.resources.stringResource
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.player_fallback_artists
import spotube.composeapp.generated.resources.player_fallback_title
import spotube.composeapp.generated.resources.player_unknown_album

internal data class PlayerArtist(
    val id: String?,
    val name: String
)

/**
 * Entries around the current one in play order. [previous]/[next] are what a skip lands on;
 * [beforePrevious]/[afterNext] are one further out, so their art is already loaded by the time
 * a skip makes them neighbours. The outer two are null when they repeat a closer entry.
 */
internal data class QueueNeighbours(
    val beforePrevious: QueueEntry? = null,
    val previous: QueueEntry? = null,
    val next: QueueEntry? = null,
    val afterNext: QueueEntry? = null
)

/**
 * Identifies the track an entry plays. Not [QueueEntry.url]: streaming entries keep a blank url
 * (only the media item gets the resolved stream url), so every one of them would match.
 */
internal val QueueEntry.queueIdentity: String
    get() = when (this) {
        is QueueEntry.StreamingTrack -> "track:${track.id}"
        is QueueEntry.LocalTrack -> "local:$url"
    }

internal data class PlayerUiState(
    val queue: List<QueueEntry> = emptyList(),
    val currentQueueEntry: QueueEntry? = null,
    val title: String = "No-op track title",
    val artists: String = "No-op artists",
    val artistList: List<PlayerArtist> = emptyList(),
    val album: String = "",
    val position: Duration = 0.milliseconds,
    val actualDuration: Duration = 0.milliseconds,
    val metadataDuration: Duration = 0.milliseconds,
    val playerState: PlayerState = PlayerState.IDLE,
    val loopState: LoopState = LoopState.NONE,
    val isShuffling: Boolean = false,
    val volume: Float = 0f,
    val neighbours: QueueNeighbours = QueueNeighbours()
) {
    val isPlaying: Boolean get() = playerState == PlayerState.PLAYING

    val coverModel: Any? get() = currentQueueEntry?.artworkModel
    val displayDuration: Duration
        get() = if (actualDuration.inWholeMilliseconds > 0L) actualDuration else metadataDuration
    val seekDuration: Duration
        get() = if (actualDuration.inWholeMilliseconds > 0L) actualDuration else Duration.ZERO
    val progress: Float
        get() = if (seekDuration.inWholeMilliseconds > 0L) {
            (position.inWholeMilliseconds.toFloat() / seekDuration.inWholeMilliseconds.toFloat())
                .coerceIn(0f, 1f)
        } else {
            0f
        }

    fun toDebugString(): String {
        return """PlayerUiState(
            queue=${queue.map { it.displayTitle() }},
            currentQueueEntry=${currentQueueEntry?.displayTitle()},
            title='$title', artists='$artists',
            album='$album', coverModel=${coverModel?.let { it::class.simpleName }},
            position=$position, actualDuration=$actualDuration, metadataDuration=$metadataDuration,
            playerState=$playerState, loopState=$loopState, isShuffling=$isShuffling, volume=$volume
          )
           """.trimIndent()
    }
}

@Composable
internal fun rememberPlayerUiState(
    audioPlayer: AudioPlayerInterface,
    audioPlayerQueue: AudioPlayerQueue
): PlayerUiState {
    val queue by audioPlayerQueue.queueFlow.collectAsState(initial = emptyList())
    val currentQueueEntry by audioPlayerQueue.currentQueueEntryFlow.collectAsState(initial = null)
    val playerState by audioPlayer.playerStateFlow.collectAsState()
    val position by audioPlayer.positionFlow.collectAsState()
    val duration by audioPlayer.durationFlow.collectAsState()
    val loopState by audioPlayer.loopStateFlow.collectAsState()
    val isShuffling by audioPlayer.shuffleModeFlow.collectAsState()
    val volume by audioPlayer.volumeFlow.collectAsState()
    val metadataDuration = (currentQueueEntry?.durationInMilliseconds() ?: 0L).milliseconds
    val fallbackTitle = stringResource(Res.string.player_fallback_title)
    val fallbackArtists = stringResource(Res.string.player_fallback_artists)
    val unknownAlbum = stringResource(Res.string.player_unknown_album)
    val neighbours = remember(queue, currentQueueEntry, loopState) {
        queueNeighbours(queue, currentQueueEntry, loopState)
    }

    val state = PlayerUiState(
        queue = queue,
        currentQueueEntry = currentQueueEntry,
        title = currentQueueEntry?.displayTitle().orEmpty().ifBlank { fallbackTitle },
        artists = currentQueueEntry?.displayArtists().orEmpty().ifBlank { fallbackArtists },
        artistList = currentQueueEntry?.displayArtistList().orEmpty(),
        album = currentQueueEntry?.displayAlbum(unknownAlbum).orEmpty(),
        position = position,
        actualDuration = duration,
        metadataDuration = metadataDuration,
        playerState = playerState,
        loopState = loopState,
        isShuffling = isShuffling,
        volume = volume,
        neighbours = neighbours
    )

//    val logger = rememberLogger<PlayerUiState>()
//    logger.d { state.toDebugString() }
    return state
}

/**
 * The entries either side of [current] in play order. Only repeat-all wraps around the ends;
 * repeat-one does not affect manual skipping.
 */
private fun queueNeighbours(
    queue: List<QueueEntry>,
    current: QueueEntry?,
    loopState: LoopState
): QueueNeighbours {
    if (current == null || queue.size < 2) return QueueNeighbours()
    val currentIdentity = current.queueIdentity
    val index = queue.indexOfFirst { it.queueIdentity == currentIdentity }
    if (index < 0) return QueueNeighbours()
    fun at(target: Int): QueueEntry? = when {
        target in queue.indices -> queue[target]
        loopState == LoopState.ALL -> queue[target.mod(queue.size)]
        else -> null
    }
    val previous = at(index - 1)
    val next = at(index + 1)
    val closer = setOfNotNull(currentIdentity, previous?.queueIdentity, next?.queueIdentity)
    val beforePrevious = at(index - 2)?.takeUnless { it.queueIdentity in closer }
    return QueueNeighbours(
        beforePrevious = beforePrevious,
        previous = previous,
        next = next,
        afterNext = at(index + 2)?.takeUnless {
            it.queueIdentity in closer || it.queueIdentity == beforePrevious?.queueIdentity
        }
    )
}

private fun QueueEntry.displayTitle(): String {
    return when (this) {
        is QueueEntry.StreamingTrack -> track.title
        is QueueEntry.LocalTrack -> name
    }
}

private fun QueueEntry.displayArtists(): String {
    return when (this) {
        is QueueEntry.StreamingTrack -> track.artists.joinToString(", ") { artist -> artist.name }
        is QueueEntry.LocalTrack -> artists.joinToString(", ")
    }
}

private fun QueueEntry.displayArtistList(): List<PlayerArtist> {
    return when (this) {
        is QueueEntry.StreamingTrack -> track.artists.map { PlayerArtist(it.id, it.name) }
        // Local tracks have no artist ids, so they are shown but not navigable.
        is QueueEntry.LocalTrack -> artists.map { PlayerArtist(id = null, name = it) }
    }
}

private fun QueueEntry.displayAlbum(unknownAlbum: String): String {
    return when (this) {
        is QueueEntry.StreamingTrack -> track.album?.title ?: unknownAlbum
        is QueueEntry.LocalTrack -> album.orEmpty()
    }
}

private fun QueueEntry.durationInMilliseconds(): Long {
    return when (this) {
        is QueueEntry.StreamingTrack -> track.durationMs
        is QueueEntry.LocalTrack -> duration
    }
}
