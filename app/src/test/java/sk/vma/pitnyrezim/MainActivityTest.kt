package sk.vma.pitnyrezim

import android.Manifest
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import sk.vma.pitnyrezim.testutil.TestApp

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @Test
    fun asksForPermissionOnlyOnFreshStart() {
        val app = ApplicationProvider.getApplicationContext<TestApp>()
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            // nové spustenie: povolenie chýba, aktivita sa spýta
            scenario.onActivity { activity ->
                val request = shadowOf(activity).lastRequestedPermission
                assertNotNull(request)
                assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), request.requestedPermissions.toList())
            }
            // otočenie telefónu: nová inštancia aktivity so savedInstanceState, žiadna nová žiadosť
            scenario.recreate()
            scenario.onActivity { activity ->
                assertNull(shadowOf(activity).lastRequestedPermission)
            }
        }
    }
}
