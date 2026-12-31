package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.domain.model.QrType
import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContentParserTest {

    @Test
    fun parsesUrlCaseInsensitively() {
        val (content, category) = ContentParser.parse("HTTPS://Example.com/Path?q=1")

        assertEquals(ScanContent.Url("HTTPS://Example.com/Path?q=1"), content)
        assertEquals(ScanCategory.URL, category)
    }

    @Test
    fun parsesMailtoQueryWithEscapes() {
        val (content, category) = ContentParser.parse(
            "MAILTO:user%40example.com?Subject=Hello+World%21&body=Line%201%0ALine%202"
        )

        assertEquals(
            ScanContent.Email(
                address = "user@example.com",
                subject = "Hello World!",
                body = "Line 1\nLine 2"
            ),
            content
        )
        assertEquals(ScanCategory.EMAIL, category)
    }

    @Test
    fun parsesMatmsgWithEscapes() {
        val (content, category) = ContentParser.parse(
            "matmsg:TO:test@example.com;SUB:Hello\\;World;BODY:Line\\nTwo\\, end;;"
        )

        assertEquals(
            ScanContent.Email(
                address = "test@example.com",
                subject = "Hello;World",
                body = "Line\nTwo, end"
            ),
            content
        )
        assertEquals(ScanCategory.EMAIL, category)
    }

    @Test
    fun parsesPhoneCaseInsensitivelyAndTrims() {
        val (content, category) = ContentParser.parse("TEL:  +49 123 456  ")

        assertEquals(ScanContent.Phone("+49 123 456"), content)
        assertEquals(ScanCategory.PHONE, category)
    }

    @Test
    fun parsesWifiEscapesAndArbitraryFieldOrder() {
        val (content, category) = ContentParser.parse(
            "wifi:P:p\\;a\\,s\\:s\\\\word\\\"q;S:My\\;Net\\, 5GHz\\: \\\"Home\\\"\\nLine;T:WPA;;"
        )

        assertEquals(
            ScanContent.Wifi(
                ssid = "My;Net, 5GHz: \"Home\"\nLine",
                password = "p;a,s:s\\word\"q",
                encryption = "WPA"
            ),
            content
        )
        assertEquals(ScanCategory.WIFI, category)
    }

    @Test
    fun parsesOpenWifiNetworksAndMissingFields() {
        val (openContent, _) = ContentParser.parse("WIFI:T:nopass;S:Guest;;")
        assertEquals(ScanContent.Wifi("Guest", "", "nopass"), openContent)

        val (partialContent, _) = ContentParser.parse("WIFI:S:OnlyNet;;")
        assertEquals(ScanContent.Wifi("OnlyNet", "", "nopass"), partialContent)
    }

    @Test
    fun parsesWifiPayloadFromQrPayloadBuilder() {
        val payload = QrPayloadBuilder.build(
            QrType.Wifi(
                ssid = "My;Net, 5GHz: \"Home\"\nLine",
                password = "p;a,s:s\\word\"",
                encryption = "WPA"
            )
        )

        val (content, _) = ContentParser.parse(payload)

        assertEquals(
            ScanContent.Wifi(
                ssid = "My;Net, 5GHz: \"Home\"\nLine",
                password = "p;a,s:s\\word\"",
                encryption = "WPA"
            ),
            content
        )
    }

    @Test
    fun parsesVCardEscapesParametersAndKeepsFirstValue() {
        val raw = listOf(
            "BEGIN:VCARD",
            "VERSION:3.0",
            "N:Doe;John;;;",
            "FN:John\\, Doe",
            "ORG:Acme\\; Inc.",
            "TEL;TYPE=CELL:+49 123",
            "EMAIL;TYPE=INTERNET:john@example.com",
            "END:VCARD"
        ).joinToString("\r\n") + "\r\nFN:ignored"

        val (content, category) = ContentParser.parse(raw)

        assertEquals(
            ScanContent.Contact(
                name = "John, Doe",
                phone = "+49 123",
                email = "john@example.com",
                organization = "Acme; Inc."
            ),
            content
        )
        assertEquals(ScanCategory.CONTACT, category)
    }

    @Test
    fun unfoldsVCardLinesAndFallsBackToStructuredName() {
        val raw = "begin:vcard\nN:Doe;Jane;;;\nFN:Jane \n Doe\nTEL;TYPE=CELL:555\nend:vcard"

        val (content, _) = ContentParser.parse(raw)

        assertEquals(
            ScanContent.Contact(
                name = "Jane Doe",
                phone = "555",
                email = null,
                organization = null
            ),
            content
        )
    }

    @Test
    fun usesStructuredNameWhenFormattedNameIsMissing() {
        val raw = "BEGIN:VCARD\r\nN:Doe;Jane;;;\r\nEND:VCARD"

        val (content, _) = ContentParser.parse(raw)

        assertEquals("Jane Doe", (content as ScanContent.Contact).name)
    }

    @Test
    fun parsesPlainTextAndNumericBarcode() {
        val (textContent, textCategory) = ContentParser.parse("hello")
        assertEquals(ScanContent.Text("hello"), textContent)
        assertEquals(ScanCategory.TEXT, textCategory)

        val (productContent, productCategory) = ContentParser.parse("123456789012")
        assertEquals(ScanContent.Text("123456789012"), productContent)
        assertEquals(ScanCategory.PRODUCT, productCategory)
    }

    @Test
    fun decodesInvalidPercentEscapesLiterally() {
        val (content, _) = ContentParser.parse("mailto:user@example.com?subject=100%ZZ")

        assertEquals(ScanContent.Email("user@example.com", "100%ZZ", null), content)
        assertNull((content as ScanContent.Email).body)
    }
}
