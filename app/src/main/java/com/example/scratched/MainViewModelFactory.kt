package com.example.scratched

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.scratched.transport.meshBLE.BleScanner
import com.example.scratched.transport.meshBLE.BleAdvertiser
import com.example.scratched.feature.chat.DirectChat
import com.example.scratched.feature.chat.ChatHistory
import com.example.scratched.utilities.stateManagers.BluetoothStateManager
import com.example.scratched.utilities.stateManagers.LocationStateManager
import com.example.scratched.onboarding.OnboardingFlowCoordinator
import com.example.scratched.onboarding.OnboardingStatusRepository
import com.example.scratched.utilities.PermissionsManager

class MainViewModelFactory(
    private val chat: DirectChat,
    private val history: ChatHistory,
    private val permissionsManager: PermissionsManager,
    private val bluetoothStateManager: BluetoothStateManager,
    private val locationStateManager: LocationStateManager,
    private val gattClientManager: BleScanner,
    private val gattServerManager: BleAdvertiser,
    private val repository: OnboardingStatusRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {

            val coordinator = OnboardingFlowCoordinator(
                permissionsManager = permissionsManager,
                bluetoothStateManager = bluetoothStateManager,
                locationStateManager = locationStateManager,
                onboardingStatusRepository = repository
            )
            return MainViewModel(
                onboardingFlowCoordinator = coordinator,
                bluetoothStatusManager = bluetoothStateManager,
                locationStateManager = locationStateManager,
                permissionsManager = permissionsManager,
                gattClientManager = gattClientManager,
                gattServerManager = gattServerManager,
                chat = chat,
                history = history
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}