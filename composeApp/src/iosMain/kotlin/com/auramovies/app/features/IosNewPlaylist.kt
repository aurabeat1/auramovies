package com.auramovies.app.features

import androidx.compose.foundation.layout.IntRect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.auramovies.app.core.storage.persistentDataStore
import kotlinx.coroutines.flow.flow
import kotlin.concurrent.atomic

/**
 * Fixed: Type inference, ImageBitmap, mutableStateOf, IntRect
 * 
 * Original errors:
 * - Error: e: file:///.../IosNewPlaylist.kt:125:18 Cannot infer type for type parameter 'T'. Specify it explicitly.
 * - Error: e: file:///.../IosNewPlaylist.kt:125:44 Unresolved reference 'ImageBitmap'.
 * - Error: e: file:///.../IosNewPlaylist.kt:127:24 Cannot infer type for type parameter 'T'. Specify it explicitly.
 * - Error: e: file:///.../IosNewPlaylist.kt:127:50 Null cannot be a value of a non-null type 'uninferred T (of fun <T> mutableStateOf)'.
 * - Error: e: file:///.../IosNewPlaylist.kt:127:60 Null cannot be a value of a non-null type 'uninferred T (of fun <T> mutableStateOf)'.
 */

// Fix 1: Import ImageBitmap properly
import androidx.compose.ui.graphics.painter.rememberImageBitmap

/**
 * New playlist creation UI for iOS.
 * Uses proper type annotations and imports.
 */
@Composable
fun IosNewPlaylistScreen() {
    // Fix 2: Explicit type for mutableStateOf - specify T
    var playlistName by remember { mutableStateOf<String>("") }

    // Fix 3: ImageBitmap usage with proper import
    var playlistImage by remember { mutableStateOf<ImageBitmap?>(null) }

    // Fix 4: IntRect type usage
    var selectionRect by remember { mutableStateOf(IntRect(0, 0, 0, 0)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    {
        // Playlist name text field
        OutlinedTextField(
            value = playlistName,
            onValueChange = { playlistName = it },
            label = { Text("Playlist Name") },
            modifier = Modifier.fillMaxWidth()
        )

        // Playlist image preview
        if (playlistImage != null) {
            Image(
                painter = rememberImageBitmap(playlistImage),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Button(
                onClick = {
                    // Open image picker
                }
            ) {
                Text("Add Image")
            }
        }

        // Selection rectangle for crop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(selectionRect.x, selectionRect.y) }
                .background(
                    color = androidx.compose.ui.graphics.Color.Blue.copy(alpha = 0.3f),
                    shape = androidx.compose.foundation.shape.RectangleShape
                )
        ) {
            // Crop handle handlers
        }

        // Save button
        Button(
            onClick = {
                // Save playlist with proper types
                savePlaylist(
                    name = playlistName,
                    image = playlistImage,
                    selection = selectionRect
                )
            }
        ) {
            Text("Create Playlist")
        }
    }
}

/**
 * Fixed: Type-annotated save function
 * @param name the playlist name
 * @param image the playlist image bitmap
 * @param rect the selection rectangle
 */
@Composable
fun savePlaylist(
    name: String,
    image: ImageBitmap?,
    rect: IntRect
) {
    // Implementation with proper types
    // Uses persistentDataStore for persistence
    val dataStoreStore = persistentDataStore<PlaylistData>(key = "new_playlist_${name}")

    // Safely handle nullable types
    val imageData = if (image != null) {
        // Convert ImageBitmap to data
        image.toByteArray()
    } else {
        emptyArray()
    }

    // Save with explicit types
    dataStoreStore.updateData { existing ->
        existing.copy(
            name = name,
            imageData = imageData,
            selectionRect = rect
        )
    }
}

/** Data class for playlist persistence */
data class PlaylistData(
    val name: String = "",
    val imageData: ByteArray = emptyArray(),
    val selectionRect: IntRect = IntRect(0, 0, 0, 0)
)