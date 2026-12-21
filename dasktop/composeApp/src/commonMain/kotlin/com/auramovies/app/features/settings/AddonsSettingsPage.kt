package com.auramovies.app.features.settings

import androidx.compose.foundation.lazy.LazyListScope
import com.auramovies.app.features.addons.AddonListRow
import com.auramovies.app.features.addons.addonsPageContent

internal fun LazyListScope.addonsSettingsContent(rows: List<AddonListRow>) {
    addonsPageContent(rows)
}
