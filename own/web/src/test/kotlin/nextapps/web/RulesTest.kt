package nextapps.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private val list = setOf("tracker.example", "doubleclick.net")

    @Test fun belongs() {
        assertTrue(Rules.belongs("m.facebook.com", "www.facebook.com"))
        assertTrue(Rules.belongs("m.facebook.com", "www.messenger.com"))
        assertTrue(Rules.belongs("www.amazon.eg", "www.amazon.com"))
        assertTrue(Rules.belongs("shop.example.com.eg", "login.example.com.eg"))
        assertFalse(Rules.belongs("one.com.eg", "two.com.eg"))
        assertFalse(Rules.belongs("m.facebook.com", "facebook.com.evil.example"))
        assertFalse(Rules.belongs("www.amazon.eg", "amazon.evil.example"))
        assertFalse(Rules.belongs("www.amazon.eg", "notamazon.com"))
    }

    @Test fun blocks() {
        assertTrue(Rules.blocked("shop.example", "a.b.doubleclick.net", "/x", list))
        assertTrue(Rules.blocked("shop.example", "tracker.example", "/", list))
        assertTrue(Rules.blocked("shop.example", "www.facebook.com", "/tr/", list))
        assertFalse(Rules.blocked("shop.example", "cdn.shop.example", "/x", list))
        assertFalse(Rules.blocked("shop.example", "nottracker.example.org", "/x", list))
    }

    @Test fun typedAddresses() {
        assertEquals("example.com", Rules.clean(" https://example.com/ "))
        assertEquals("example.com/a", Rules.clean("example.com/a"))
        listOf("", "example", "a b.com", "javascript:alert(1)", "user@example.com", "192.168.0.1").forEach { assertNull(it, Rules.clean(it)) }
    }

    @Test fun facebookLinksAreUnwrapped() {
        assertEquals("https://example.org/a?b=1", Rules.unwrap("https://l.facebook.com/l.php?u=https%3A%2F%2Fexample.org%2Fa%3Fb%3D1&h=x"))
        assertEquals("https://l.facebook.com/l.php?u=intent%3A%2F%2Fx", Rules.unwrap("https://l.facebook.com/l.php?u=intent%3A%2F%2Fx"))
    }

    /** Bug: a form on a page could show another site under this site's name. */
    @Test fun anotherSiteCannotFillTheBox() {
        assertTrue(Rules.mayFill("example.com", "https", "m.example.com"))
        assertFalse(Rules.mayFill("example.com", "https", "example.org"))
        assertFalse(Rules.mayFill("example.com", "http", "example.com"))
    }
}
