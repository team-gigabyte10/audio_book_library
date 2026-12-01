package com.gigabyte.bookstore.presentation.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Safely unwraps nested ContextWrappers to locate the host [Activity], if any.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
