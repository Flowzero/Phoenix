package com.example.scratched.ui

import android.app.Activity
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.location.LocationManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.scratched.MainActivity
import com.example.scratched.NearbyPerson
import com.example.scratched.PhoenixConversation
import com.example.scratched.feature.chat.ChatHistory
import com.example.scratched.feature.chat.ChatMessage
import com.example.scratched.feature.chat.ChatPhase
import com.example.scratched.feature.chat.ChatState
import com.example.scratched.feature.chat.Conversation
import com.example.scratched.onboarding.OnboardingPrefsRepository
import com.example.scratched.ui.phoenix.PhoenixHome
import com.example.scratched.ui.phoenix.PhoenixTab
import com.example.scratched.ui.theme.ScratchedTheme
import com.example.scratched.user.UserProfile
import com.example.scratched.utilities.PermissionsManager
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-notnight-mdpi")
class PhoenixLayoutTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val self = UserProfile(1, "Лиса")
    private val peer = NearbyPerson(UserProfile(2, "Сокол"), "00:00:00:00:00:02")
    private val thread = Conversation(UserProfile(3, "Филин"), ChatMessage("Созвонимся завтра", false))

    @Test
    @Config(sdk = [29], qualifiers = "w320dp-h640dp-notnight-mdpi")
    fun narrowNetworkUsesTheRealPersonCallbackAndSavedChatList() {
        var opened: NearbyPerson? = null
        var openedThread: Conversation? = null
        setHome(onPerson = { opened = it }, onThread = { openedThread = it })
        compose.onNodeWithText("Найдено поблизости").assertIsDisplayed()
        capture("network-320")
        compose.onNodeWithText("Сокол").performScrollTo().performClick()
        assertEquals(peer, opened)
        compose.onNodeWithContentDescription("Раздел Чаты").performClick()
        compose.onNodeWithText("Созвонимся завтра").performScrollTo().performClick()
        assertEquals(thread, openedThread)
        capture("chats-320")
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land-notnight-mdpi")
    fun wideCalendarAndProfileAreUsableWithTheNavigationRail() {
        setHome()
        compose.onNodeWithText("Сокол").assertIsDisplayed()
        capture("network-landscape")
        compose.onNodeWithContentDescription("Раздел Календарь").performClick()
        compose.onNodeWithText("Добавить событие").assertIsDisplayed()
        compose.onNodeWithContentDescription("Следующий месяц").assertIsDisplayed()
        capture("calendar-landscape")
        compose.onNodeWithText("Добавить событие").performClick()
        compose.onNode(hasSetTextAction() and hasText("Название")).performTextInput("Проверка календаря")
        compose.onNodeWithText("Сохранить").performScrollTo().performClick()
        compose.onNodeWithText("Проверка календаря").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Раздел Профиль").performClick()
        compose.onNodeWithText("Изменить имя").assertIsDisplayed()
        capture("profile-landscape")
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land-notnight-mdpi")
    fun landscapeChatKeepsTheComposerAndAttachmentPreviewReachable() {
        var sent: String? = null
        compose.setContent {
            ScratchedTheme(darkTheme = true) {
                PhoenixConversation(
                    state = ChatState(ChatPhase.READY, peer.profile, "Соединение установлено"),
                    messages = listOf(ChatMessage("На связи", true), ChatMessage("Привет!", false)),
                    readFailed = false, onLoadOlder = null, send = { sent = it }, close = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithText("Сокол").assertIsDisplayed()
        compose.onNodeWithText("На связи").assertIsDisplayed()
        capture("chat-landscape-dark")
        compose.onNode(hasSetTextAction() and hasText("Сообщение")).performTextInput("Текст теста")
        compose.onNodeWithContentDescription("Отправить").performClick()
        assertEquals("Текст теста", sent)
        compose.onNodeWithContentDescription("Вложения").performClick()
        compose.onNodeWithText("Предпросмотр вложений").assertIsDisplayed()
        compose.onNodeWithText("Работа").performScrollTo().performClick()
        compose.onNodeWithText("document.docx").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun portraitNetworkShowsVectorArtworkInBothThemes() {
        setHome()
        compose.onNodeWithText("Найдено поблизости").assertIsDisplayed()
        capture("network-portrait")
        compose.onNodeWithContentDescription("Тёмная тема").performClick()
        capture("network-portrait-dark")
    }

    private fun setHome(
        onPerson: (NearbyPerson) -> Unit = {},
        onThread: (Conversation) -> Unit = {}
    ) {
        compose.setContent {
            var tab by rememberSaveable { mutableStateOf(PhoenixTab.NETWORK) }
            var dark by rememberSaveable { mutableStateOf(false) }
            ScratchedTheme(darkTheme = dark) {
                PhoenixHome(
                    tab, { tab = it }, self, listOf(peer), listOf(thread), null, false,
                    onPerson, onThread, {}, {}, { dark = !dark }
                )
            }
        }
    }

    private fun capture(filename: String) {
        compose.runOnIdle { captureActivity(compose.activity, filename) }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-notnight-mdpi")
class PhoenixNavigationTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun mainActivityOpensSavedMessagesFromTheRealDatabase() {
        val app = RuntimeEnvironment.getApplication()
        val permissions = PermissionsManager(app)
        shadowOf(app).grantPermissions(*(permissions.getRequiredPermissions() + permissions.getOptionalPermissions()).toTypedArray())
        shadowOf(app).grantPermissions("${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE, true)
        shadowOf((app.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter).setEnabled(true)
        shadowOf(app.getSystemService(Context.LOCATION_SERVICE) as LocationManager).setLocationEnabled(true)
        OnboardingPrefsRepository(app).markComplete()
        val peer = UserProfile(15, "Рысь")
        ChatHistory.shared(app).append(peer, ChatMessage("Запись из SQLite", false))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            compose.onNodeWithContentDescription("Раздел Чаты").performClick()
            compose.waitUntil(5_000) {
                runCatching { compose.onNodeWithText("Запись из SQLite").fetchSemanticsNode() }.isSuccess
            }
            compose.onNodeWithText("Запись из SQLite").performScrollTo().performClick()
            compose.onNodeWithText("Сохранённая переписка").assertIsDisplayed()
            compose.waitUntil(5_000) {
                runCatching { compose.onNodeWithText("Запись из SQLite").fetchSemanticsNode() }.isSuccess
            }
            compose.onNodeWithText("Запись из SQLite").assertIsDisplayed()
            compose.runOnIdle { captureActivity(controller.get(), "history-portrait") }
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    @Config(qualifiers = "w720dp-h360dp-land-notnight-mdpi")
    fun onboardingStartsInLandscape() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            compose.onNodeWithText("Welcome!").assertIsDisplayed()
            compose.onNodeWithText("Get started").performScrollTo().assertIsDisplayed()
            compose.runOnIdle { captureActivity(controller.get(), "setup-landscape") }
        } finally {
            controller.pause().stop().destroy()
        }
    }
}

private fun captureActivity(activity: Activity, filename: String) {
    val view = activity.window.decorView
    val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    view.draw(Canvas(image))
    val folder = File("build/visual-phoenix").apply { mkdirs() }
    File(folder, "$filename.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    image.recycle()
}
