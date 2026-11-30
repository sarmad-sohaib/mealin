package com.sarmad.mealin.water

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The consumed total is already on the state. This test does not add container sizes.

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import com.sarmad.mealin.R
import java.util.Collections

class WaterScreenTest : Instrumentation() {
    override fun onStart() {
        super.onStart()
        val status = Bundle().apply {
            putString("class", TEST_CLASS)
            putString("test", TEST_NAME)
        }
        sendStatus(STATUS_START, status)
        val failure = runCatching { showStateAndSendLogIntent() }
        val error = failure.exceptionOrNull()
        if (error == null) {
            sendStatus(STATUS_OK, status)
            finish(Activity.RESULT_OK, Bundle())
            return
        }
        status.putString("stack", error.stackTraceToString())
        status.putString("stream", error.message.orEmpty())
        sendStatus(STATUS_FAILURE, status)
        finish(Activity.RESULT_CANCELED, status)
    }

    private fun showStateAndSendLogIntent() {
        val state = fixtureWaterState()
        WaterScreenLaunch.state = state
        WaterScreenLaunch.intents.clear()
        WaterScreenLaunch.appContext = targetContext
        val intent = Intent().setClassName(
            context.packageName,
            WaterScreenActivity::class.java.name,
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivitySync(intent)
        waitForIdleSync()

        val consumed = targetContext.getString(R.string.water_consumed, state.consumedMillilitres)
        val goal = targetContext.getString(R.string.water_goal, state.goalMillilitres)
        val remaining = targetContext.getString(R.string.water_remaining, state.remainingMillilitres)
        val logLabel = targetContext.getString(R.string.water_log)
        val root = waitForText(consumed)

        check(hasText(root, goal)) {
            "Goal text was not on screen.\n${dump(root)}"
        }
        check(hasText(root, remaining)) {
            "Remaining text was not on screen.\n${dump(root)}"
        }
        val clicked = clickLabeled(waitForText(logLabel), logLabel)
        check(clicked) {
            "Could not click $logLabel.\n${dump(uiAutomation.rootInActiveWindow)}"
        }
        waitForIdleSync()
        check(WaterScreenLaunch.intents.toList() == listOf(WaterIntent.LogWater)) {
            "Expected LogWater. Captured ${WaterScreenLaunch.intents.toList()}."
        }
    }

    private fun waitForText(expected: String): AccessibilityNodeInfo {
        val deadline = SystemClock.uptimeMillis() + WAIT_MILLIS
        var lastTree = "no window"
        while (SystemClock.uptimeMillis() < deadline) {
            waitForIdleSync()
            val root = uiAutomation.rootInActiveWindow
            if (root != null) {
                lastTree = dump(root)
                if (hasText(root, expected)) {
                    return root
                }
            }
            Thread.sleep(POLL_MILLIS)
        }
        error("Did not find \"$expected\".\n$lastTree")
    }
}

class WaterScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContext = WaterScreenLaunch.appContext
        setContent {
            CompositionLocalProvider(LocalContext provides appContext) {
                MaterialTheme {
                    WaterScreen(
                        state = WaterScreenLaunch.state,
                        onIntent = { intent -> WaterScreenLaunch.intents.add(intent) },
                    )
                }
            }
        }
    }
}

private object WaterScreenLaunch {
    lateinit var state: WaterState
    lateinit var appContext: Context
    val intents: MutableList<WaterIntent> = Collections.synchronizedList(mutableListOf())
}

private fun fixtureWaterState(): WaterState {
    return WaterState(
        containers = listOf(
            WaterContainer(
                id = 2L,
                name = "Small Glass",
                millilitres = 250,
            ),
            WaterContainer(
                id = 9L,
                name = "Travel Bottle",
                millilitres = 800,
            ),
        ),
        selectedContainerId = 9L,
        consumedMillilitres = 1300,
        goalMillilitres = 1750,
        remainingMillilitres = 640,
    )
}

private fun hasText(
    node: AccessibilityNodeInfo?,
    expected: String,
): Boolean {
    if (node == null) {
        return false
    }
    val values = listOf(node.text?.toString(), node.contentDescription?.toString())
    if (values.any { value -> value?.contains(expected) == true }) {
        return true
    }
    for (index in 0 until node.childCount) {
        if (hasText(node.getChild(index), expected)) {
            return true
        }
    }
    return false
}

private fun clickLabeled(
    node: AccessibilityNodeInfo?,
    label: String,
): Boolean {
    if (node == null) {
        return false
    }
    val values = listOf(node.text?.toString(), node.contentDescription?.toString())
    if (values.any { value -> value?.contains(label) == true }) {
        var clickable: AccessibilityNodeInfo? = node
        while (clickable != null) {
            if (clickable.isClickable && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            clickable = clickable.parent
        }
    }
    for (index in 0 until node.childCount) {
        if (clickLabeled(node.getChild(index), label)) {
            return true
        }
    }
    return false
}

private fun dump(node: AccessibilityNodeInfo?): String {
    if (node == null) {
        return "no window"
    }
    val lines = mutableListOf<String>()
    appendNode(node, depth = 0, lines = lines)
    return lines.take(MAX_DUMP_LINES).joinToString(separator = "\n")
}

private fun appendNode(
    node: AccessibilityNodeInfo,
    depth: Int,
    lines: MutableList<String>,
) {
    if (lines.size >= MAX_DUMP_LINES) {
        return
    }
    val text = node.text?.toString().orEmpty()
    val description = node.contentDescription?.toString().orEmpty()
    if (text.isNotEmpty() || description.isNotEmpty() || node.isClickable) {
        lines.add(
            "${"  ".repeat(depth)}text=$text description=$description clickable=${node.isClickable}",
        )
    }
    for (index in 0 until node.childCount) {
        val child = node.getChild(index) ?: continue
        appendNode(child, depth + 1, lines)
    }
}

private const val TEST_CLASS = "com.sarmad.mealin.water.WaterScreenTest"
private const val TEST_NAME = "showsConsumedMillilitresAndSendsLogIntent"
private const val STATUS_OK = 0
private const val STATUS_START = 1
private const val STATUS_FAILURE = -2
private const val WAIT_MILLIS = 15_000L
private const val POLL_MILLIS = 250L
private const val MAX_DUMP_LINES = 80
