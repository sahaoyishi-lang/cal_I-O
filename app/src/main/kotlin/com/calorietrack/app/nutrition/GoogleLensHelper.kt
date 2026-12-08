package com.calorietrack.app.nutrition

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Integrates with Google Lens on the user's Android device so any food photo
 * (from camera or gallery) can be visually identified via Google Lens.
 */
object GoogleLensHelper {

    private const val LENS_PACKAGE = "com.google.ar.lens"
    private const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"
    private const val LENS_SHARE_ACTIVITY = "com.google.android.apps.search.lens.LensShareEntryPointActivity"
    private const val LENS_MAIN_ACTIVITY = "com.google.android.apps.search.lens.LensActivity"

    /**
     * Saves the upright food bitmap to an app cache file and wraps it in a secure
     * FileProvider content:// URI so Google Lens can read it across Android 11-16.
     */
    fun saveBitmapForLens(context: Context, bitmap: Bitmap): Uri? {
        return try {
            val lensFile = File(context.cacheDir, "food_lens_share.jpg")
            FileOutputStream(lensFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", lensFile)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Launches Google Lens directly with the given food image URI.
     * Falls back cleanly across standalone Google Lens, Google App Lens entrypoints,
     * and Android's share sheet if needed.
     */
    fun launchGoogleLensWithPhoto(context: Context, imageUri: Uri): Boolean {
        val pm = context.packageManager

        fun buildShareIntent(): Intent {
            return Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                clipData = ClipData.newUri(context.contentResolver, "Food Photo", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        // 1. Standalone Google Lens app (com.google.ar.lens)
        val standaloneLensIntent = buildShareIntent().apply {
            setPackage(LENS_PACKAGE)
        }
        if (standaloneLensIntent.resolveActivity(pm) != null) {
            return tryStartIntent(context, standaloneLensIntent, imageUri, LENS_PACKAGE)
        }

        // 2. Google App's dedicated Lens Share EntryPoint (bypasses Search/Chrome disambiguation)
        val googleLensEntryIntent = buildShareIntent().apply {
            component = ComponentName(GOOGLE_APP_PACKAGE, LENS_SHARE_ACTIVITY)
        }
        if (googleLensEntryIntent.resolveActivity(pm) != null) {
            return tryStartIntent(context, googleLensEntryIntent, imageUri, GOOGLE_APP_PACKAGE)
        }

        // 3. Google App general image share (routes into Google Lens visual search)
        val googleAppIntent = buildShareIntent().apply {
            setPackage(GOOGLE_APP_PACKAGE)
        }
        if (googleAppIntent.resolveActivity(pm) != null) {
            return tryStartIntent(context, googleAppIntent, imageUri, GOOGLE_APP_PACKAGE)
        }

        // 4. Fallback: Android Chooser for visual search / Lens
        return try {
            val chooser = Intent.createChooser(buildShareIntent(), "Identify food with Google Lens").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Google Lens is not available on this device. You can still write, speak, or pick the meal below.",
                Toast.LENGTH_LONG
            ).show()
            false
        }
    }

    /**
     * Opens Google Lens live camera directly without requiring a pre-captured photo.
     */
    fun launchGoogleLensLiveCamera(context: Context): Boolean {
        val pm = context.packageManager

        // 1. Standard google://lens deep link
        val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google://lens"))
        if (deepLinkIntent.resolveActivity(pm) != null) {
            try {
                context.startActivity(deepLinkIntent)
                return true
            } catch (_: Exception) {
            }
        }

        // 2. Standalone Google Lens launch intent
        pm.getLaunchIntentForPackage(LENS_PACKAGE)?.let { intent ->
            try {
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
            }
        }

        // 3. Google App LensActivity
        val lensActivityIntent = Intent(Intent.ACTION_VIEW).apply {
            component = ComponentName(GOOGLE_APP_PACKAGE, LENS_MAIN_ACTIVITY)
        }
        if (lensActivityIntent.resolveActivity(pm) != null) {
            try {
                context.startActivity(lensActivityIntent)
                return true
            } catch (_: Exception) {
            }
        }

        Toast.makeText(
            context,
            "Google Lens app not found. Use Camera or Gallery to scan food instead.",
            Toast.LENGTH_LONG
        ).show()
        return false
    }

    private fun tryStartIntent(
        context: Context,
        intent: Intent,
        imageUri: Uri,
        targetPackage: String
    ): Boolean {
        return try {
            context.grantUriPermission(
                targetPackage,
                imageUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
