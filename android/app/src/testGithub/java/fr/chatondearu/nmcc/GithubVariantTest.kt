package fr.chatondearu.nmcc

import android.content.pm.PackageManager
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The `github` variant keeps the SMS filter (ADR-017). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GithubVariantTest {

    @Test
    fun theMergedManifestKeepsTheSmsFilter() {
        val app = NmccApp.instance
        val info = app.packageManager.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_RECEIVERS,
        )
        val permissions = info.requestedPermissions.orEmpty().toList()
        assertTrue("android.permission.RECEIVE_SMS" in permissions)
        assertTrue("android.permission.READ_SMS" in permissions)
        assertTrue(info.receivers.orEmpty().any { it.name == "fr.chatondearu.nmcc.sms.SmsFilterReceiver" })
    }
}
