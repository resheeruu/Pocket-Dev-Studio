package com.pocketdevstudio.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FindReplaceTest {

    @Test
    fun `finds all literal matches left to right`() {
        val matches = FindReplace.findAll("abc abc abc", "abc", matchCase = true)

        assertEquals(3, matches.size)
        assertEquals(0, matches[0].first)
        assertEquals(4, matches[1].first)
        assertEquals(8, matches[2].first)
    }

    @Test
    fun `empty query finds nothing`() {
        assertEquals(emptyList<IntRange>(), FindReplace.findAll("text", "", matchCase = true))
    }

    @Test
    fun `case-insensitive search matches regardless of case`() {
        val matches = FindReplace.findAll("Foo foo FOO", "foo", matchCase = false)
        assertEquals(3, matches.size)

        val strict = FindReplace.findAll("Foo foo FOO", "foo", matchCase = true)
        assertEquals(1, strict.size)
    }

    @Test
    fun `regex metacharacters are treated literally`() {
        val matches = FindReplace.findAll("a.c abc", "a.c", matchCase = true)
        assertEquals(1, matches.size)
        assertEquals(0, matches[0].first)
    }

    @Test
    fun `next and previous wrap around the match list`() {
        val matches = FindReplace.findAll("x x x", "x", matchCase = true)

        assertEquals(0, FindReplace.nextMatchIndex(matches, 100))
        assertEquals(1, FindReplace.nextMatchIndex(matches, 0))
        assertEquals(2, FindReplace.previousMatchIndex(matches, 0))
        assertEquals(0, FindReplace.previousMatchIndex(matches, 1))
    }

    @Test
    fun `replace one changes only the chosen match`() {
        val text = "aa aa aa"
        val matches = FindReplace.findAll(text, "aa", matchCase = true)
        val result = FindReplace.replaceOne(text, matches, 1, "bb")

        assertEquals("aa bb aa", result)
    }

    @Test
    fun `replace all changes every match`() {
        val text = "a-a-a"
        val matches = FindReplace.findAll(text, "-", matchCase = true)
        assertEquals("a+b+a", FindReplace.replaceAll(text, matches, "+"))
    }

    @Test
    fun `replace all with empty match list returns text unchanged`() {
        val text = "nothing here"
        assertEquals(text, FindReplace.replaceAll(text, emptyList(), "x"))
    }

    @Test
    fun `offsets account for surrogate pairs`() {
        // Emoji are 2 UTF-16 units; the match after them must start at 4.
        val text = "\uD83D\uDE00 val"
        val matches = FindReplace.findAll(text, "val", matchCase = true)
        assertEquals(4, matches[0].first)
    }
}
