package com.charlietaff.mytalkingtaff.game

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.viewModelScope
import com.charlietaff.mytalkingtaff.Hero
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.character.CharacterState
import com.charlietaff.mytalkingtaff.chat.ChatBrain
import com.charlietaff.mytalkingtaff.chat.ChatClient
import com.charlietaff.mytalkingtaff.chat.ChatTurn
import com.charlietaff.mytalkingtaff.chat.Intent
import com.charlietaff.mytalkingtaff.chat.Persona
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class ChatMsg(val fromUser: Boolean, val text: String, val thumb: ImageBitmap? = null, val ai: Boolean = false)

/**
 * "Hey Chat": talk to whoever is hosting (Charlie or Ben), and send a photo of your homework.
 * Offline they banter and decline the homework. With AI mode on (your own API key, pasted in
 * the chat settings and stored only on this phone) they answer for real and work through the
 * photo like a tutor.
 */
class ChatSession(private val vm: TaffViewModel) {
    val messages = mutableStateListOf<ChatMsg>()
    var typing by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var aiOn by mutableStateOf(false)
        private set
    var hasKey by mutableStateOf(false)
        private set
    var pendingThumb by mutableStateOf<ImageBitmap?>(null)
        private set
    private var pendingJpeg: ByteArray? = null

    private val client = ChatClient()
    private val prefs by lazy { vm.getApplication<Application>().getSharedPreferences("chat", Context.MODE_PRIVATE) }

    init {
        aiOn = runCatching { prefs.getBoolean("ai_on", false) }.getOrDefault(false)
        hasKey = runCatching { !prefs.getString("api_key", "").isNullOrBlank() }.getOrDefault(false)
    }

    val persona: Persona get() = if (vm.hero == Hero.BEN) Persona.BEN else Persona.CHARLIE

    fun open() {
        if (messages.isEmpty()) messages.add(ChatMsg(false, ChatBrain.greeting(persona)))
    }

    fun saveKey(raw: String) {
        val k = raw.trim()
        prefs.edit().putString("api_key", k).apply()
        hasKey = k.isNotEmpty()
        if (!hasKey) setAi(false)
    }

    fun clearKey() = saveKey("")

    fun setAi(on: Boolean) {
        aiOn = on && hasKey
        prefs.edit().putBoolean("ai_on", aiOn).apply()
    }

    fun clearPhoto() {
        pendingThumb = null
        pendingJpeg = null
    }

    fun clearChat() {
        messages.clear()
        error = null
        open()
    }

    /** Decode and shrink a picked photo off the main thread. */
    fun attach(uri: Uri) {
        vm.viewModelScope.launch(Dispatchers.IO) {
            val cr = vm.getApplication<Application>().contentResolver
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
                val bmp = cr.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                } ?: return@runCatching
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
                val scale = 360f / max(bmp.width, bmp.height)
                val thumb = Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true)
                pendingJpeg = out.toByteArray()
                pendingThumb = thumb.asImageBitmap()
            }.onFailure { error = "Couldn't read that photo." }
        }
    }

    fun send(raw: String) {
        val text = raw.trim()
        val photo = pendingJpeg
        val thumb = pendingThumb
        if (text.isEmpty() && photo == null) return
        if (typing) return
        error = null
        messages.add(ChatMsg(true, text, thumb))
        clearPhoto()
        typing = true
        val who = persona
        vm.viewModelScope.launch {
            delay(600)
            var reply: String? = null
            var viaAi = false
            val key = runCatching { prefs.getString("api_key", "").orEmpty() }.getOrDefault("")
            if (aiOn && key.isNotBlank()) {
                val history = messages.map { ChatTurn(it.fromUser, it.text) }
                try {
                    reply = client.ask(key, who, history, photo)
                    viaAi = true
                } catch (e: Exception) {
                    error = "AI mode failed (${e.message ?: e.javaClass.simpleName}). Using offline chat."
                }
            }
            val offline = reply == null
            val finalReply = reply ?: ChatBrain.reply(text, who, hasPhoto = photo != null)
            messages.add(ChatMsg(false, finalReply, ai = viaAi))
            typing = false
            val declined = offline && ChatBrain.intent(text, photo != null) == Intent.HOMEWORK
            vm.perform(if (declined) CharacterState.ANNOYED else CharacterState.TALKING, speakable(finalReply), null, null, 4200)
        }
    }

    /** Keep the spoken part to a couple of sentences; the full text stays on screen. */
    private fun speakable(s: String): String {
        if (s.length <= 220) return s
        val cut = s.take(220)
        val end = max(cut.lastIndexOf('.'), max(cut.lastIndexOf('!'), cut.lastIndexOf('?')))
        return if (end > 80) cut.take(end + 1) else cut
    }
}
