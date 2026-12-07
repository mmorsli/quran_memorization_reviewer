package org.quranreviewer.matcher

import org.quranreviewer.matcher.TestText.falaq
import org.quranreviewer.matcher.TestText.fatiha
import org.quranreviewer.matcher.TestText.heard
import org.quranreviewer.matcher.TestText.nas
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WrongAyahJumpTest {
    private val index = AyahIndex(fatiha + falaq + nas)
    private val matcher = RecitationMatcher(index = index)

    @Test
    fun `drifting from An-Nas into the similar opening of Al-Falaq is detected`() {
        // Starts An-Nas correctly, then continues with Al-Falaq after the shared opening.
        val r = matcher.match(nas.subList(0, 2), heard("قل أعوذ برب الفلق من شر ما خلق"))
        val jump = r.jumps.single()
        assertEquals(AyahRef(114, 1), jump.atAyah)
        assertEquals(AyahRef(113, 2), jump.heardFrom)
    }

    @Test
    fun `correct recitation reports no jump`() {
        val r = matcher.match(nas, heard(nas.joinToString(" ") { it.text }))
        assertTrue(r.jumps.isEmpty())
    }
}
