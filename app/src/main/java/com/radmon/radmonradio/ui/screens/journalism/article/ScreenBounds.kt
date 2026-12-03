/** Screen-space bounds, so a photo's position in the article lines up with the full-screen viewer's window. */
package com.radmon.radmonradio.ui.screens.journalism.article

import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow

// bound to device root
fun LayoutCoordinates.boundsOnScreen(view: View): Rect {
    val location = IntArray(2)
    view.getLocationOnScreen(location)
    return boundsInWindow().translate(Offset(location[0].toFloat(), location[1].toFloat()))
}
