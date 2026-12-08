package app.anchor

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import app.anchor.data.AnchorDb
import app.anchor.data.Settings
import app.anchor.detect.RuleSet

class AnchorApp : Application() {
    val settings by lazy { Settings(this) }
    val db by lazy { AnchorDb.create(this) }
    val rules by lazy { RuleSet.parse(assets.open("rules.json").bufferedReader().use { it.readText() }) }

    /** Every installed app that opens web links: these get the URL check. */
    fun browserPackages(): Set<String> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }
            .filter { it != packageName }
            .toSet()
    }
}

val Context.anchor: AnchorApp get() = applicationContext as AnchorApp
