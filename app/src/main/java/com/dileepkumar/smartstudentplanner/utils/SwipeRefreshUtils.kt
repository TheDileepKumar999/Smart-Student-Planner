package com.dileepkumar.smartstudentplanner.utils

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.dileepkumar.smartstudentplanner.R

/**
 * Extension to apply consistent Studenfy purple theme and styling to SwipeRefreshLayout.
 */
fun SwipeRefreshLayout.applyAppTheme() {
    setColorSchemeResources(
        R.color.primary,
        R.color.secondary,
        R.color.tertiary
    )
}
