package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.domain.model.QrType
import com.google.zxing.BarcodeFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class QrPayloadBuilderTest {

    @Test
    fun textPhoneAndBarcodePayloadsAreUnchanged() {
        assertEquals("Hello World", QrPayloadBuilder.build(QrType.Text("Hello World")))
        assertEquals("tel:+49 123 456", QrPayloadBuilder.build(QrType.Phone(" +49 123 456 ")))
        assertEquals(
            "123456789012",
            QrPayloadBuilder.build(QrType.Barcode("123456789012", BarcodeFormat.UPC_A))
        )
    }

    @Test
    fun urlWithoutSchemeGetsHttps() {
        assertEquals("https://example.com/path", QrPayloadBuilder.build(QrType.Url("example.com/path")))
        assertEquals("https://www.example.com", QrPayloadBuilder.build(QrType.Url("  www.example.com  ")))
    }

    @Test
    fun urlWithExistingSchemeIsKept() {
        assertEquals("https://example.com", QrPayloadBuilder.build(QrType.Url("https://example.com")))
        assertEquals("http://example.com/a?b=1", QrPayloadBuilder.build(QrType.Url("http://example.com/a?b=1")))
        assertEquals(
            "ftp://files.example.com/a.zip",
            QrPayloadBuilder.build(QrType.Url("ftp://files.example.com/a.zip"))
        )
        assertEquals("mailto:max@example.com", QrPayloadBuilder.build(QrType.Url("mailto:max@example.com")))
        assertEquals(
            "custom+app://open?id=1",
            QrPayloadBuilder.build(QrType.Url("custom+app://open?id=1"))
        )
    }

    @Test
    fun wifiPayloadForWpaEscapesSpecialCharacters() {
        val payload = QrPayloadBuilder.build(
            QrType.Wifi(
                ssid = "My;Net, 5GHz: \"Home\"\nLine",
                password = "p;a,s:s\\word\"",
                encryption = "WPA"
            )
        )

        assertEquals(
            "WIFI:T:WPA;S:My\\;Net\\, 5GHz\\: \\\"Home\\\"\\\nLine;P:p\\;a\\,s\\:s\\\\word\\\";;",
            payload
        )
    }

    @Test
    fun wifiPayloadSupportsWepWpa2AndOpenNetworks() {
        assertEquals(
            "WIFI:T:WEP;S:OldNet;P:abc;;",
            QrPayloadBuilder.build(QrType.Wifi("OldNet", "abc", "WEP"))
        )
        assertEquals(
            "WIFI:T:WPA;S:Home;P:secret;;",
            QrPayloadBuilder.build(QrType.Wifi("Home", "secret", "WPA2"))
        )
        assertEquals(
            "WIFI:T:nopass;S:Guest;;",
            QrPayloadBuilder.build(QrType.Wifi("Guest", "ignored", "NOPASS"))
        )
        assertEquals(
            "WIFI:T:nopass;S:Open;;",
            QrPayloadBuilder.build(QrType.Wifi("Open", "ignored", ""))
        )
    }

    @Test
    fun vcardEscapesFields() {
        val payload = QrPayloadBuilder.build(
            QrType.Contact(
                firstName = "Max;Jr.",
                lastName = "Mustermann, Sr.",
                phone = "+49 123",
                email = "max@example.com",
                organization = "ACME\\Corp\nLab"
            )
        )

        assertEquals(
            listOf(
                "BEGIN:VCARD",
                "VERSION:3.0",
                "N:Mustermann\\, Sr.;Max\\;Jr.;;;",
                "FN:Max\\;Jr. Mustermann\\, Sr.",
                "ORG:ACME\\\\Corp\\nLab",
                "TEL:+49 123",
                "EMAIL:max@example.com",
                "END:VCARD"
            ).joinToString("\r\n"),
            payload
        )
    }

    @Test
    fun vcardOmitsBlankOptionalFields() {
        val payload = QrPayloadBuilder.build(
            QrType.Contact(
                firstName = "Max",
                lastName = "",
                phone = "",
                email = "",
                organization = ""
            )
        )

        assertEquals(
            listOf(
                "BEGIN:VCARD",
                "VERSION:3.0",
                "N:;Max;;;",
                "FN:Max",
                "END:VCARD"
            ).joinToString("\r\n"),
            payload
        )
    }

    @Test
    fun emailPayloadUsesPlainMailtoWhenSubjectAndBodyAreBlank() {
        assertEquals("mailto:max@example.com", QrPayloadBuilder.build(QrType.Email("max@example.com")))
    }

    @Test
    fun emailPayloadPercentEncodesSubjectAndBody() {
        val payload = QrPayloadBuilder.build(
            QrType.Email(
                recipient = "max@example.com",
                subject = "Hi; there: 50%, a,b & Grüße",
                body = "Line 1\nLine 2 \\ end"
            )
        )

        assertEquals(
            "mailto:max@example.com?subject=Hi%3B%20there%3A%2050%25%2C%20a%2Cb%20%26%20Gr%C3%BC%C3%9Fe&body=Line%201%0ALine%202%20%5C%20end",
            payload
        )
    }
}
