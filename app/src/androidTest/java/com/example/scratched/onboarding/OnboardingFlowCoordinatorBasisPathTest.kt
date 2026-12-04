package com.example.scratched.onboarding

import android.Manifest
import android.app.UiAutomation
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.scratched.utilities.PermissionsManager
import com.example.scratched.utilities.bluetooth.BluetoothAdapterWrapper
import com.example.scratched.utilities.bluetooth.BluetoothState
import com.example.scratched.utilities.stateManagers.BluetoothStateManager
import com.example.scratched.utilities.stateManagers.LocationAdapterWrapper
import com.example.scratched.utilities.stateManagers.LocationStateManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Basis-path tests for OnboardingFlowCoordinator.navigateToNextStep().
 *
 * Run on an Android 13+ device/emulator. Permission grants are restored after each test.
 * getNextMissingState() is treated as a called method in the control-flow graph; the fixtures
 * configure its outcomes to reach the requested transition path.
 */
@RunWith(AndroidJUnit4::class)
class OnboardingFlowCoordinatorBasisPathTest {

    private lateinit var context: Context
    private lateinit var uiAutomation: UiAutomation
    private lateinit var requiredPermissions: List<String>
    private var savedPermissions: Map<String, Boolean> = emptyMap()
    private var shellIdentityAdopted = false

    @Before
    fun setUp() {
        assumeTrue("These paths require Android 13+ notification permission behavior",
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        context = instrumentation.targetContext
        uiAutomation = instrumentation.uiAutomation
        uiAutomation.adoptShellPermissionIdentity(
            "android.permission.GRANT_RUNTIME_PERMISSIONS",
            "android.permission.REVOKE_RUNTIME_PERMISSIONS"
        )
        shellIdentityAdopted = true

        requiredPermissions = PermissionsManager(context).getRequiredPermissions()
        val permissionsToSave = (requiredPermissions + Manifest.permission.POST_NOTIFICATIONS).distinct()
        savedPermissions = permissionsToSave.associateWith {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        permissionsToSave.forEach(::grant)
    }

    @After
    fun restorePermissions() {
        if (!shellIdentityAdopted) return
        try {
            savedPermissions.forEach { (permission, wasGranted) ->
                if (wasGranted) grant(permission) else revoke(permission)
            }
        } finally {
            uiAutomation.dropShellPermissionIdentity()
            shellIdentityAdopted = false
        }
    }

    private fun grant(permission: String) {
        uiAutomation.grantRuntimePermission(context.packageName, permission)
    }

    private fun revoke(permission: String) {
        uiAutomation.revokeRuntimePermission(context.packageName, permission)
    }

    private fun grantAllRequired() {
        requiredPermissions.forEach(::grant)
    }

    private fun fixture(
        firstTime: Boolean = false,
        completed: Boolean = true,
        bluetoothState: BluetoothState = BluetoothState.ENABLED,
        bluetoothEnabled: Boolean = true,
        locationEnabled: Boolean = true
    ): Fixture {
        val repository = FakeRepository(firstTime, completed)
        val bluetoothManager = BluetoothStateManager(
            context,
            FakeBluetoothAdapter(bluetoothState, bluetoothEnabled)
        )
        val locationManager = LocationStateManager(FakeLocationAdapter(locationEnabled))
        val coordinator = OnboardingFlowCoordinator(
            PermissionsManager(context),
            bluetoothManager,
            locationManager,
            repository
        )
        return Fixture(coordinator, repository)
    }

    private fun reachAbout(fixture: Fixture) {
        fixture.coordinator.startAppFlow()
        assertEquals(OnboardingState.WELCOME, fixture.coordinator.currentState.value)
        fixture.coordinator.navigateToNextStep()
        assertEquals(OnboardingState.ABOUT, fixture.coordinator.currentState.value)
    }

    @Test
    fun p01_welcomeToAbout() {
        val f = fixture(firstTime = true, completed = false)
        f.coordinator.startAppFlow()

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.ABOUT, f.coordinator.currentState.value)
        assertEquals(0, f.repository.markCompleteCalls)
    }

    @Test
    fun p02_aboutToBluetoothWhenBluetoothPermissionIsMissing() {
        val f = fixture(firstTime = true, completed = false)
        revoke(Manifest.permission.BLUETOOTH_SCAN)
        reachAbout(f)

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.BLUETOOTH, f.coordinator.currentState.value)
        assertEquals(0, f.repository.markCompleteCalls)
    }

    @Test
    fun p03_aboutToCompletedWhenAllRequirementsBecomeSatisfied() {
        val f = fixture(firstTime = true, completed = false)
        reachAbout(f)
        f.repository.firstTimeLaunch = false
        f.repository.completed = true

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.COMPLETED, f.coordinator.currentState.value)
        assertEquals(1, f.repository.markCompleteCalls)
    }

    @Test
    fun p04_bluetoothToBluetoothWhilePermissionIsStillMissing() {
        val f = fixture()
        revoke(Manifest.permission.BLUETOOTH_SCAN)
        f.coordinator.startAppFlow()
        assertEquals(OnboardingState.BLUETOOTH, f.coordinator.currentState.value)

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.BLUETOOTH, f.coordinator.currentState.value)
    }

    @Test
    fun p05_enableBluetoothRemainsWhenAdapterIsDisabled() {
        val f = fixture(bluetoothState = BluetoothState.DISABLED, bluetoothEnabled = false)
        f.coordinator.startAppFlow()
        assertEquals(OnboardingState.ENABLE_BLUETOOTH, f.coordinator.currentState.value)

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.ENABLE_BLUETOOTH, f.coordinator.currentState.value)
    }

    @Test
    fun p06_locationRemainsWhenLocationPermissionIsMissing() {
        val f = fixture()
        revoke(Manifest.permission.ACCESS_FINE_LOCATION)
        f.coordinator.startAppFlow()
        assertEquals(OnboardingState.LOCATION, f.coordinator.currentState.value)

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.LOCATION, f.coordinator.currentState.value)
    }

    @Test
    fun p07_enableLocationRemainsWhenLocationServiceIsDisabled() {
        val f = fixture(locationEnabled = false)
        f.coordinator.startAppFlow()
        assertEquals(OnboardingState.ENABLE_LOCATION, f.coordinator.currentState.value)

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.ENABLE_LOCATION, f.coordinator.currentState.value)
    }

    @Test
    fun p08_notificationMovesToAllSet() {
        val f = fixture(firstTime = true, completed = false)
        revoke(Manifest.permission.POST_NOTIFICATIONS)
        reachAbout(f)
        f.coordinator.navigateToNextStep()
        assertEquals(OnboardingState.NOTIFICATION, f.coordinator.currentState.value)

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.ALL_SET, f.coordinator.currentState.value)
    }

    @Test
    fun p09_allSetMovesToCompletedAndPersistsCompletion() {
        val f = fixture(firstTime = true, completed = false)
        reachAbout(f)
        f.coordinator.navigateToNextStep()
        assertEquals(OnboardingState.ALL_SET, f.coordinator.currentState.value)

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.COMPLETED, f.coordinator.currentState.value)
        assertEquals(1, f.repository.markCompleteCalls)
    }

    @Test
    fun p10_completedRemainsCompletedWithoutMarkingAgain() {
        val f = fixture()
        f.coordinator.startAppFlow()
        assertEquals(OnboardingState.COMPLETED, f.coordinator.currentState.value)

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.COMPLETED, f.coordinator.currentState.value)
        assertEquals(0, f.repository.markCompleteCalls)
    }

    @Test
    fun p11_completedMovesBackToBluetoothWhenPermissionIsRevoked() {
        val f = fixture()
        f.coordinator.startAppFlow()
        assertEquals(OnboardingState.COMPLETED, f.coordinator.currentState.value)
        revoke(Manifest.permission.BLUETOOTH_SCAN)

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.BLUETOOTH, f.coordinator.currentState.value)
        assertEquals(0, f.repository.markCompleteCalls)
    }

    @Test
    fun p12_failedStateRemainsOnErrorScreen() {
        val f = fixture(
            bluetoothState = BluetoothState.NOT_SUPPORTED,
            bluetoothEnabled = false
        )
        f.coordinator.startAppFlow()
        val failed = f.coordinator.currentState.value as OnboardingState.FAILED

        f.coordinator.navigateToNextStep()

        assertEquals(failed, f.coordinator.currentState.value)
        assertTrue(failed.errorMessage.contains("not supported"))
        assertEquals(0, f.repository.markCompleteCalls)
    }

    @Test
    fun p13_requiredPermissionRejectedReevaluatesRequirements() {
        val f = fixture()
        revoke(Manifest.permission.BLUETOOTH_SCAN)
        f.coordinator.startAppFlow()
        assertEquals(OnboardingState.BLUETOOTH, f.coordinator.currentState.value)

        f.coordinator.onHandlePermissionsResult(
            mapOf(Manifest.permission.BLUETOOTH_SCAN to false)
        )
        assertEquals(
            OnboardingState.REQUIRED_PERMISSION_REJECTED,
            f.coordinator.currentState.value
        )

        f.coordinator.navigateToNextStep()

        assertEquals(OnboardingState.BLUETOOTH, f.coordinator.currentState.value)
    }

    private data class Fixture(
        val coordinator: OnboardingFlowCoordinator,
        val repository: FakeRepository
    )

    private class FakeRepository(
        var firstTimeLaunch: Boolean,
        var completed: Boolean
    ) : OnboardingStatusRepository {
        var markCompleteCalls: Int = 0

        override fun isFirstTimeLaunch(): Boolean = firstTimeLaunch
        override fun isCompleted(): Boolean = completed

        override fun markComplete() {
            markCompleteCalls++
            firstTimeLaunch = false
            completed = true
        }

        override fun resetCompletion() {
            firstTimeLaunch = true
            completed = false
        }
    }

    private class FakeBluetoothAdapter(
        private val state: BluetoothState,
        private val enabled: Boolean
    ) : BluetoothAdapterWrapper {
        override fun isSupported(): Boolean = state != BluetoothState.NOT_SUPPORTED
        override fun isEnabled(): Boolean = enabled
        override fun getEnableIntent(): Intent? = null
        override fun getState(): BluetoothState = state
        override fun getAdapterName(): String? = "Lab test adapter"
    }

    private class FakeLocationAdapter(
        private val enabled: Boolean
    ) : LocationAdapterWrapper {
        override fun isEnabled(): Boolean = enabled
        override fun getEnableIntent(): Intent = Intent()
    }
}
