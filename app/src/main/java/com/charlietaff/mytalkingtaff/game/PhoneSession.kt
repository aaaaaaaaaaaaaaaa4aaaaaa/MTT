package com.charlietaff.mytalkingtaff.game

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.charlietaff.mytalkingtaff.TaffViewModel
import com.charlietaff.mytalkingtaff.film.CharlieBoxd
import com.charlietaff.mytalkingtaff.phone.Email
import com.charlietaff.mytalkingtaff.phone.EmailContext
import com.charlietaff.mytalkingtaff.phone.Emails
import com.charlietaff.mytalkingtaff.phone.FilmLog
import com.charlietaff.mytalkingtaff.phone.ScoresClient
import com.charlietaff.mytalkingtaff.phone.ScoresResult
import kotlinx.coroutines.launch

/** Charlie's phone: live football scores, his film diary, a made-up inbox and a VR football app. */
class PhoneSession(private val vm: TaffViewModel) {
    var scores by mutableStateOf<ScoresResult?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    val read = mutableStateListOf<String>()

    private val client by lazy { ScoresClient(vm.getApplication<Application>()) }

    fun refresh(force: Boolean = false) {
        if (loading || (scores != null && !force)) return
        loading = true
        vm.viewModelScope.launch {
            scores = client.load()
            loading = false
        }
        vm.film.loadDiary(force = force)
    }

    /** Film logs: his live diary when it has loaded, otherwise the saved defaults. */
    fun films(): List<FilmLog> {
        val live = vm.film.diary?.entries.orEmpty().filter { it.rating != null }
        return if (live.isNotEmpty()) live.map { FilmLog(it.filmTitle, it.stars) }
        else CharlieBoxd.recent.map { FilmLog(it.title, CharlieBoxd.starString(it.halfStars)) }
    }

    fun inbox(): List<Email> {
        val p = vm.player.value
        val ctx = EmailContext(System.currentTimeMillis(), scores?.matches.orEmpty(), films(), p.stat(Stat.PEN_GOALS), p.coins)
        return Emails.inbox(ctx).sortedBy { it.ageMinutes }
    }

    fun unread(): Int = inbox().count { it.id !in read }

    fun markRead(id: String) {
        if (id !in read) read.add(id)
    }
}
