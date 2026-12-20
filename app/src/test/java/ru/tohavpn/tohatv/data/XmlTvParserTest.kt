package ru.tohavpn.tohatv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XmlTvParserTest {

    @Test
    fun parsesXmlTvTimestampWithOffset() {
        val ms = XmlTvParser.parseXmlTvTime("20261220180000 +0300")
        assertTrue(ms > 0)
        val same = XmlTvParser.parseXmlTvTime("20261220180000+0300")
        assertEquals(ms, same)
    }

    @Test
    fun emptyTimestampIsZero() {
        assertEquals(0L, XmlTvParser.parseXmlTvTime(null))
        assertEquals(0L, XmlTvParser.parseXmlTvTime(""))
        assertEquals(0L, XmlTvParser.parseXmlTvTime("nope"))
    }
}
