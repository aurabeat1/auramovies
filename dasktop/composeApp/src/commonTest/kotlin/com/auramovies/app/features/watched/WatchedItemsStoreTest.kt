package com.auramovies.app.features.watched

import com.auramovies.app.features.tracking.TrackingProviderId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class WatchedItemsStoreTest {
    @Test
    fun `concurrent updates publish coherent item snapshots`() = runBlocking {
        val store = WatchedItemsStore()

        coroutineScope {
            repeat(4) { writer ->
                launch(Dispatchers.Default) {
                    repeat(500) { index ->
                        val key = "$writer:$index"
                        val item = WatchedItem(
                            id = key,
                            type = "movie",
                            name = key,
                            markedAtEpochMs = index.toLong(),
                        )
                        store.update { auramoviesItems, providerItems, dirtyAuramoviesKeys, dirtyProviderKeys ->
                            auramoviesItems[key] = item
                            providerItems
                                .getOrPut(TrackingProviderId.TRAKT, ::mutableMapOf)[key] = item
                            dirtyAuramoviesKeys += key
                            dirtyProviderKeys
                                .getOrPut(TrackingProviderId.TRAKT, ::mutableSetOf) += key
                        }
                    }
                }
            }
            repeat(4) {
                launch(Dispatchers.Default) {
                    repeat(500) {
                        store.read { auramoviesItems, providerItems, dirtyAuramoviesKeys, dirtyProviderKeys ->
                            val auramoviesKeys = auramoviesItems.keys.toSet()
                            assertEquals(auramoviesKeys, providerItems[TrackingProviderId.TRAKT].orEmpty().keys)
                            assertEquals(auramoviesKeys, dirtyAuramoviesKeys)
                            assertEquals(auramoviesKeys, dirtyProviderKeys[TrackingProviderId.TRAKT].orEmpty())
                        }
                    }
                }
            }
        }

        store.read { auramoviesItems, providerItems, dirtyAuramoviesKeys, dirtyProviderKeys ->
            assertEquals(2_000, auramoviesItems.size)
            assertEquals(auramoviesItems.keys, providerItems[TrackingProviderId.TRAKT].orEmpty().keys)
            assertEquals(auramoviesItems.keys, dirtyAuramoviesKeys)
            assertEquals(auramoviesItems.keys, dirtyProviderKeys[TrackingProviderId.TRAKT])
        }
    }
}
