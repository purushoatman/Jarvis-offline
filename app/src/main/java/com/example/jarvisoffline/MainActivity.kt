
package com.example.jarvisoffline

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var transcript: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var status: TextView

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var pendingContactAction: String? = null
    private var pendingContactName: String? = null
    private var pendingMessage: String? = null

    private val audioPermission = 501
    private val contactsPermission = 502
    private val speechRequest = 503

    private val cyan = Color.rgb(0, 229, 255)
    private val muted = Color.rgb(135, 177, 190)
    private val panel = Color.rgb(10, 25, 39)
    private val bg = Color.rgb(3, 10, 20)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        tts = TextToSpeech(this, this)

        buildUi()

        addMessage(
            "JARVIS",
            "All local systems ready. Say help to hear available commands."
        )
    }

    private fun buildUi() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
            setBackgroundColor(bg)
        }

        root.addView(
            TextView(this).apply {
                text = "J.A.R.V.I.S"
                textSize = 27f
                letterSpacing = .22f
                setTextColor(cyan)
                typeface = Typeface.create(
                    "sans-serif-light",
                    Typeface.BOLD
                )
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(-1, dp(48))
        )

        root.addView(
            TextView(this).apply {
                text = "PERSONAL OFFLINE ASSISTANT  •  v2.0"
                textSize = 10f
                letterSpacing = .16f
                setTextColor(muted)
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(-1, dp(25))
        )

        status = TextView(this).apply {
            text = "● STANDBY | OFFLINE MODE"
            textSize = 11f
            letterSpacing = .08f
            setTextColor(Color.rgb(80, 230, 170))
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(10))
        }

        root.addView(status)

        scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(panel)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        transcript = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(transcript)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        root.addView(
            Button(this).apply {
                text = "🎙  SPEAK TO JARVIS"
                textSize = 14f
                setTextColor(Color.BLACK)
                setBackgroundColor(cyan)
                setOnClickListener {
                    startSpeech()
                }
            },
            LinearLayout.LayoutParams(-1, dp(54)).apply {
                topMargin = dp(12)
            }
        )

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        input = EditText(this).apply {
            hint = "Type a command..."
            setHintTextColor(muted)
            setTextColor(Color.WHITE)

            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEND

            setPadding(dp(12), 0, dp(12), 0)
            setBackgroundColor(panel)

            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_SEND) {
                    sendTyped()
                    true
                } else {
                    false
                }
            }
        }

        row.addView(
            input,
            LinearLayout.LayoutParams(0, dp(52), 1f)
        )

        row.addView(
            Button(this).apply {
                text = "SEND"
                setTextColor(cyan)
                setBackgroundColor(panel)
                setOnClickListener {
                    sendTyped()
                }
            },
            LinearLayout.LayoutParams(dp(82), dp(52))
        )

        root.addView(
            row,
            LinearLayout.LayoutParams(-1, dp(52)).apply {
                topMargin = dp(9)
            }
        )

        setContentView(root)
    }

    private fun startSpeech() {

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            reply("Speech recognition is unavailable. Please type your command.")
            return
        }

        if (
            checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                audioPermission
            )
            return
        }

        val i = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                Locale.US.toLanguageTag()
            )

            putExtra(
                RecognizerIntent.EXTRA_MAX_RESULTS,
                3
            )

            putExtra(
                RecognizerIntent.EXTRA_PREFER_OFFLINE,
                true
            )

            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "Speak your command in English"
            )
        }

        try {
            status.text = "● LISTENING..."
            startActivityForResult(i, speechRequest)

        } catch (_: Exception) {
            status.text = "● STANDBY"
            reply("Speech input could not start. Try typing.")
        }
    }

    @Deprecated("Platform speech input activity")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == speechRequest) {

            status.text = "● STANDBY | OFFLINE MODE"

            if (resultCode == RESULT_OK) {

                val words =
                    data?.getStringArrayListExtra(
                        RecognizerIntent.EXTRA_RESULTS
                    )

                val phrase = words?.firstOrNull().orEmpty()

                if (phrase.isNotBlank()) {
                    addMessage("YOU", phrase)
                    handle(phrase)
                } else {
                    reply("I didn't catch that. Please repeat.")
                }

            } else {
                reply("Listening cancelled or unavailable.")
            }
        }
    }

    override fun onRequestPermissionsResult(
        req: Int,
        perms: Array<out String>,
        grants: IntArray
    ) {
        super.onRequestPermissionsResult(req, perms, grants)

        if (req == audioPermission) {
            if (grants.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                startSpeech()
            } else {
                reply("Microphone permission was not granted.")
            }
        }

        if (req == contactsPermission) {

            if (grants.firstOrNull() == PackageManager.PERMISSION_GRANTED) {

                resolveContactAndAct(
                    pendingContactName.orEmpty(),
                    pendingContactAction.orEmpty(),
                    pendingMessage
                )

            } else {
                reply("Contacts permission was not granted.")
            }
        }
    }

    private fun sendTyped() {

        val phrase = input.text.toString().trim()

        if (phrase.isNotEmpty()) {
            input.setText("")
            addMessage("YOU", phrase)
            handle(phrase)
        }
    }

    private fun handle(raw: String) {

        val s = raw.trim()
        val q = s.lowercase(Locale.US)

        when {

            q == "help" || q.contains("what can you do") -> {
                reply(
                    "I can set alarms, open installed apps, open your music player, find contacts for calls and messages, manage Do Not Disturb with permission, and tell the time. Calls open the dialer and messages open a draft for you to review and send."
                )
            }

            q.contains("time") -> {
                reply(
                    "The time is " +
                    SimpleDateFormat("h:mm a", Locale.US).format(Date())
                )
            }

            q.contains("date") -> {
                reply(
                    "Today is " +
                    SimpleDateFormat(
                        "EEEE, MMMM d, yyyy",
                        Locale.US
                    ).format(Date())
                )
            }

            q.startsWith("set alarm") ||
            q.startsWith("wake me") -> {
                setAlarm(q)
            }

            q.contains("disable alarm") ||
            q.contains("show alarms") ||
            q.contains("manage alarms") -> {
                openAlarmManager()
            }

            q.startsWith("open ") -> {
                openApp(s.substringAfter("open ").trim())
            }

            q.contains("play music") ||
            q == "play my music" ||
            q == "open music" -> {
                openMusic()
            }

            q.startsWith("call ") -> {
                requestContact(
                    s.substringAfter("call ").trim(),
                    "call",
                    null
                )
            }

            q.startsWith("send msg to ") ||
            q.startsWith("send message to ") -> {

                val prefix =
                    if (q.startsWith("send msg to ")) {
                        "send msg to "
                    } else {
                        "send message to "
                    }

                val rest = s.substring(prefix.length).trim()

                val split = rest.split(
                    Regex(
                        "\\s+(saying|that|message)\\s+",
                        RegexOption.IGNORE_CASE
                    ),
                    limit = 2
                )

                if (split.size < 2) {
                    reply(
                        "Say: send msg to Alex saying Hello, how are you?"
                    )
                } else {
                    requestContact(
                        split[0].trim(),
                        "sms",
                        split[1].trim()
                    )
                }
            }

            q.startsWith("enable dnd") ||
            q.startsWith("turn on dnd") ||
            q.startsWith("do not disturb on") -> {
                setDnd(true)
            }

            q.startsWith("disable dnd") ||
            q.startsWith("turn off dnd") ||
            q.startsWith("do not disturb off") -> {
                setDnd(false)
            }

            else -> {
                reply(
                    "I heard: $s. Say help to hear supported commands."
                )
            }
        }
    }

    private fun setAlarm(q: String) {

        val match = Regex(
            """(?:set alarm for|wake me at)\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm)?"""
        ).find(q)

        if (match == null) {
            reply("Try: set alarm for 6:30 AM.")
            return
        }

        var hour = match.groupValues[1].toIntOrNull() ?: return
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val ampm = match.groupValues[3]

        if (minute !in 0..59 || hour !in 1..12) {
            reply("Please give a valid time, such as 6:30 AM.")
            return
        }

        if (ampm == "pm" && hour < 12) hour += 12
        if (ampm == "am" && hour == 12) hour = 0

        val i = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, "JARVIS alarm")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }

        launchIntent(
            i,
            "Opening Clock to confirm your alarm."
        )
    }

    private fun openAlarmManager() {

        val i = Intent(AlarmClock.ACTION_SHOW_ALARMS)

        if (!canHandle(i)) {
            reply(
                "Your Clock app does not provide an alarm list action. Please open Clock manually to disable an existing alarm."
            )
        } else {
            launchIntent(
                i,
                "Opening your alarms. Select the alarm you want to disable."
            )
        }
    }

    private fun openApp(name: String) {

        val pm = packageManager

        val launcher = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)

        val matches = pm.queryIntentActivities(launcher, 0)

        val target = matches.firstOrNull {
            it.loadLabel(pm).toString().equals(name, true)
        } ?: matches.firstOrNull {
            it.loadLabel(pm).toString().contains(name, true)
        }

        if (target == null) {
            reply("I couldn't find an installed app named $name.")
            return
        }

        val launch = pm.getLaunchIntentForPackage(
            target.activityInfo.packageName
        )

        if (launch != null) {
            launchIntent(
                launch,
                "Opening ${target.loadLabel(pm)}."
            )
        } else {
            reply("I found $name but couldn't launch it.")
        }
    }

    private fun openMusic() {

        val i = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_APP_MUSIC)

        if (canHandle(i)) {
            launchIntent(i, "Opening your music app.")
        } else {

            val pm = packageManager

            val matches = pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER),
                0
            )

            val target = matches.firstOrNull {
                it.loadLabel(pm).toString().contains("music", true)
            }

            val launch = target?.let {
                pm.getLaunchIntentForPackage(
                    it.activityInfo.packageName
                )
            }

            if (launch != null) {
                launchIntent(
                    launch,
                    "Opening ${target.loadLabel(pm)}."
                )
            } else {
                reply(
                    "I couldn't identify a music app. Say open followed by your music app's name."
                )
            }
        }
    }

    private fun requestContact(
        name: String,
        action: String,
        message: String?
    ) {

        if (name.isBlank()) {
            reply("Please say the contact name.")
            return
        }

        pendingContactName = name
        pendingContactAction = action
        pendingMessage = message

        if (
            checkSelfPermission(Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {

            requestPermissions(
                arrayOf(Manifest.permission.READ_CONTACTS),
                contactsPermission
            )

        } else {
            resolveContactAndAct(name, action, message)
        }
    }

    private fun resolveContactAndAct(
        name: String,
        action: String,
        message: String?
    ) {

        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(name)
        )

        var number: String? = null

        contentResolver.query(
            uri,
            arrayOf(
                ContactsContract.PhoneLookup.NUMBER,
                ContactsContract.PhoneLookup.DISPLAY_NAME
            ),
            null,
            null,
            null
        )?.use { cursor ->

            if (cursor.moveToFirst()) {
                number = cursor.getString(0)
            }
        }

        if (number.isNullOrBlank()) {
            reply(
                "I couldn't find a phone number for $name in your contacts."
            )
            return
        }

        if (action == "call") {

            val i = Intent(
                Intent.ACTION_DIAL,
                Uri.parse("tel:${Uri.encode(number)}")
            )

            launchIntent(
                i,
                "I found $name. Review the number and tap call."
            )

        } else {

            val i = Intent(
                Intent.ACTION_SENDTO,
                Uri.parse("smsto:${Uri.encode(number)}")
            ).apply {
                putExtra("sms_body", message.orEmpty())
            }

            launchIntent(
                i,
                "Message draft prepared for $name. Review it and press send."
            )
        }
    }

    private fun setDnd(enable: Boolean) {

        val nm = getSystemService(
            NOTIFICATION_SERVICE
        ) as NotificationManager

        if (!nm.isNotificationPolicyAccessGranted) {

            reply(
                "Please grant Do Not Disturb access on the next screen. Then repeat your command."
            )

            startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            )

            return
        }

        nm.setInterruptionFilter(
            if (enable) {
                NotificationManager.INTERRUPTION_FILTER_NONE
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
        )

        reply(
            if (enable) {
                "Do Not Disturb enabled."
            } else {
                "Do Not Disturb disabled."
            }
        )
    }

    private fun canHandle(i: Intent): Boolean {
        return i.resolveActivity(packageManager) != null
    }

    private fun launchIntent(
        i: Intent,
        spoken: String
    ) {

        try {
            startActivity(i)
            reply(spoken)

        } catch (_: Exception) {
            reply(
                "Android could not open that action on this device."
            )
        }
    }

    private fun reply(message: String) {
        addMessage("JARVIS", message)
        speak(message)
    }

    private fun addMessage(
        sender: String,
        message: String
    ) {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(10),
                dp(8),
                dp(10),
                dp(10)
            )

            setBackgroundColor(
                Color.rgb(14, 35, 51)
            )
        }

        card.addView(
            TextView(this).apply {
                text = sender
                textSize = 10f
                letterSpacing = .12f

           
