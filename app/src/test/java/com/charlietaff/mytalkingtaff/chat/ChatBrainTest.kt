package com.charlietaff.mytalkingtaff.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChatBrainTest {
    @Test fun detectsIntents() {
        assertEquals(Intent.HOMEWORK, ChatBrain.intent("can you do my maths homework"))
        assertEquals(Intent.HOMEWORK, ChatBrain.intent("look at this", hasPhoto = true))
        assertEquals(Intent.GREETING, ChatBrain.intent("hey"))
        assertEquals(Intent.GREETING, ChatBrain.intent("Ay up"))
        assertEquals(Intent.FOOTBALL, ChatBrain.intent("who is Vardy"))
        assertEquals(Intent.KALI, ChatBrain.intent("sudo apt install"))
        assertEquals(Intent.BRIGHTON, ChatBrain.intent("up the albion"))
        assertEquals(Intent.KARTS, ChatBrain.intent("fastest lap ever"))
        assertEquals(Intent.AI, ChatBrain.intent("is the chatbot clever"))
        assertEquals(Intent.THANKS, ChatBrain.intent("cheers mate"))
        assertEquals(Intent.QUESTION, ChatBrain.intent("what time is it?"))
        assertEquals(Intent.UNKNOWN, ChatBrain.intent("purple monkey"))
    }

    @Test fun wholeWordsOnly() {
        // "ai" must not match inside "rain" or "again"; "hi" not inside "this".
        assertEquals(Intent.UNKNOWN, ChatBrain.intent("rain again this"))
    }

    @Test fun everyPersonaHasLinesForEveryIntent() {
        Persona.entries.forEach { p -> Intent.entries.forEach { i ->
            val l = ChatBrain.lines(p, i)
            assertTrue("$p $i", l.size >= 2 && l.all { it.isNotBlank() })
        } }
    }

    @Test fun photosAreDeclinedWithAStudyTip() {
        Persona.entries.forEach { p ->
            val r = ChatBrain.reply("", p, hasPhoto = true, random = Random(1))
            assertTrue(r, ChatBrain.lines(p, Intent.HOMEWORK).any { r.startsWith(it) })
            assertTrue(r, ChatBrain.studyTips.any { r.endsWith(it) })
        }
    }

    @Test fun charlieAndBenSoundDifferent() {
        assertTrue(ChatBrain.lines(Persona.CHARLIE, Intent.KARTS) != ChatBrain.lines(Persona.BEN, Intent.KARTS))
        assertTrue(ChatBrain.lines(Persona.BEN, Intent.BRIGHTON).any { it.contains("Albion") || it.contains("Seagulls") })
    }

    @Test fun deterministicWithSeed() {
        assertEquals(ChatBrain.reply("hello", Persona.BEN, random = Random(7)), ChatBrain.reply("hello", Persona.BEN, random = Random(7)))
    }
}
