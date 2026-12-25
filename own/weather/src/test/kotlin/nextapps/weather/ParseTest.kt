package nextapps.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParseTest {

    @Test fun readsTheForecast() {
        val w = Parse.weather(
            """{"current":{"temperature_2m":21.6,"relative_humidity_2m":48,"weather_code":2,"wind_speed_10m":13.4,"wind_direction_10m":350,"is_day":1},
            "daily":{"time":["2030-01-01","2030-01-02"],"weather_code":[0,61],"temperature_2m_max":[22.5,18.4],"temperature_2m_min":[-0.4,9.6]}}"""
        )
        assertEquals(22, w.temp); assertEquals(13, w.wind); assertEquals(48, w.humidity)
        assertEquals(2, w.days.size); assertEquals(0, w.days[0].low); assertEquals(10, w.days[1].low)
    }

    /** Was shown as "5\u00b0-" in Arabic. */
    @Test fun minusStaysInFrontInArabic() = assertEquals("\u200E-5\u00b0", Parse.degrees(-5))

    @Test fun oneKindOfDigits() = assertEquals("7:21", Parse.digits("\u0667:\u0662\u0661"))

    @Test fun noCityIsAnEmptyList() = assertTrue(Parse.cities("""{"generationtime_ms":0.5}""").isEmpty())

    @Test fun windNamesAndArrowsAgree() {
        assertEquals(0, Parse.eighth(350)); assertEquals(0, Parse.eighth(10)); assertEquals(2, Parse.eighth(90)); assertEquals(0, Parse.eighth(360))
        assertEquals("\u2193", Parse.arrow(0)) // from the north, so it blows to the south
        assertEquals("\u2190", Parse.arrow(90))
    }
}
