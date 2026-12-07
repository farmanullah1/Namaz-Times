package com.example.domain.model

import androidx.compose.runtime.Immutable
import java.util.Locale

@Immutable
data class OfflineCity(
    val id: String,
    val city: String,
    val country: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String
) {
    val displayLabel: String get() = "$city, $country"
}

/**
 * Curated offline world city catalog (with true coordinates & IANA timezones) for cold-start
 * onboarding and travel setup without network lookups or manual decimal entry.
 */
object OfflineCityCatalog {

    val cities: List<OfflineCity> = listOf(
        // Middle East & North Africa
        OfflineCity("makkah", "Makkah", "Saudi Arabia", "MENA", 21.4225, 39.8262, "Asia/Riyadh"),
        OfflineCity("madinah", "Madinah", "Saudi Arabia", "MENA", 24.4672, 39.6111, "Asia/Riyadh"),
        OfflineCity("riyadh", "Riyadh", "Saudi Arabia", "MENA", 24.7136, 46.6753, "Asia/Riyadh"),
        OfflineCity("jeddah", "Jeddah", "Saudi Arabia", "MENA", 21.4858, 39.1925, "Asia/Riyadh"),
        OfflineCity("dubai", "Dubai", "UAE", "MENA", 25.2048, 55.2708, "Asia/Dubai"),
        OfflineCity("abudhabi", "Abu Dhabi", "UAE", "MENA", 24.4539, 54.3773, "Asia/Dubai"),
        OfflineCity("doha", "Doha", "Qatar", "MENA", 25.2854, 51.5310, "Asia/Qatar"),
        OfflineCity("kuwait", "Kuwait City", "Kuwait", "MENA", 29.3759, 47.9774, "Asia/Kuwait"),
        OfflineCity("muscat", "Muscat", "Oman", "MENA", 23.5880, 58.3829, "Asia/Muscat"),
        OfflineCity("amman", "Amman", "Jordan", "MENA", 31.9454, 35.9284, "Asia/Amman"),
        OfflineCity("jerusalem", "Al-Quds / Jerusalem", "Palestine", "MENA", 31.7683, 35.2137, "Asia/Jerusalem"),
        OfflineCity("cairo", "Cairo", "Egypt", "MENA", 30.0444, 31.2357, "Africa/Cairo"),
        OfflineCity("alexandria", "Alexandria", "Egypt", "MENA", 31.2001, 29.9187, "Africa/Cairo"),
        OfflineCity("casablanca", "Casablanca", "Morocco", "MENA", 33.5731, -7.5898, "Africa/Casablanca"),
        OfflineCity("rabat", "Rabat", "Morocco", "MENA", 34.0209, -6.8416, "Africa/Casablanca"),
        OfflineCity("tunis", "Tunis", "Tunisia", "MENA", 36.8065, 10.1815, "Africa/Tunis"),
        OfflineCity("algiers", "Algiers", "Algeria", "MENA", 36.7538, 3.0588, "Africa/Algiers"),

        // Europe & Turkiye
        OfflineCity("istanbul", "Istanbul", "Turkiye", "Europe", 41.0082, 28.9784, "Europe/Istanbul"),
        OfflineCity("ankara", "Ankara", "Turkiye", "Europe", 39.9334, 32.8597, "Europe/Istanbul"),
        OfflineCity("london", "London", "United Kingdom", "Europe", 51.5074, -0.1278, "Europe/London"),
        OfflineCity("birmingham", "Birmingham", "United Kingdom", "Europe", 52.4862, -1.8904, "Europe/London"),
        OfflineCity("manchester", "Manchester", "United Kingdom", "Europe", 53.4808, -2.2426, "Europe/London"),
        OfflineCity("paris", "Paris", "France", "Europe", 48.8566, 2.3522, "Europe/Paris"),
        OfflineCity("berlin", "Berlin", "Germany", "Europe", 52.5200, 13.4050, "Europe/Berlin"),
        OfflineCity("frankfurt", "Frankfurt", "Germany", "Europe", 50.1109, 8.6821, "Europe/Berlin"),
        OfflineCity("amsterdam", "Amsterdam", "Netherlands", "Europe", 52.3676, 4.9041, "Europe/Amsterdam"),
        OfflineCity("brussels", "Brussels", "Belgium", "Europe", 50.8503, 4.3517, "Europe/Brussels"),
        OfflineCity("madrid", "Madrid", "Spain", "Europe", 40.4168, -3.7038, "Europe/Madrid"),
        OfflineCity("rome", "Rome", "Italy", "Europe", 41.9028, 12.4964, "Europe/Rome"),
        OfflineCity("zurich", "Zurich", "Switzerland", "Europe", 47.3769, 8.5417, "Europe/Zurich"),
        OfflineCity("vienna", "Vienna", "Austria", "Europe", 48.2082, 16.3738, "Europe/Vienna"),
        OfflineCity("stockholm", "Stockholm", "Sweden", "Europe", 59.3293, 18.0686, "Europe/Stockholm"),
        OfflineCity("oslo", "Oslo", "Norway", "Europe", 59.9139, 10.7522, "Europe/Oslo"),
        OfflineCity("sarajevo", "Sarajevo", "Bosnia & Herzegovina", "Europe", 43.8563, 18.4131, "Europe/Sarajevo"),

        // South & Central Asia
        OfflineCity("karachi", "Karachi", "Pakistan", "South Asia", 24.8607, 67.0011, "Asia/Karachi"),
        OfflineCity("lahore", "Lahore", "Pakistan", "South Asia", 31.5204, 74.3587, "Asia/Karachi"),
        OfflineCity("islamabad", "Islamabad", "Pakistan", "South Asia", 33.6844, 73.0479, "Asia/Karachi"),
        OfflineCity("delhi", "New Delhi", "India", "South Asia", 28.6139, 77.2090, "Asia/Kolkata"),
        OfflineCity("mumbai", "Mumbai", "India", "South Asia", 19.0760, 72.8777, "Asia/Kolkata"),
        OfflineCity("hyderabad", "Hyderabad", "India", "South Asia", 17.3850, 78.4867, "Asia/Kolkata"),
        OfflineCity("bengaluru", "Bengaluru", "India", "South Asia", 12.9716, 77.5946, "Asia/Kolkata"),
        OfflineCity("dhaka", "Dhaka", "Bangladesh", "South Asia", 23.8103, 90.4125, "Asia/Dhaka"),
        OfflineCity("colombo", "Colombo", "Sri Lanka", "South Asia", 6.9271, 79.8612, "Asia/Colombo"),
        OfflineCity("tashkent", "Tashkent", "Uzbekistan", "Central Asia", 41.2995, 69.2401, "Asia/Tashkent"),
        OfflineCity("almaty", "Almaty", "Kazakhstan", "Central Asia", 43.2220, 76.8512, "Asia/Almaty"),

        // Southeast & East Asia
        OfflineCity("kualalumpur", "Kuala Lumpur", "Malaysia", "SE Asia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        OfflineCity("singapore", "Singapore", "Singapore", "SE Asia", 1.3521, 103.8198, "Asia/Singapore"),
        OfflineCity("jakarta", "Jakarta", "Indonesia", "SE Asia", -6.2088, 106.8456, "Asia/Jakarta"),
        OfflineCity("surabaya", "Surabaya", "Indonesia", "SE Asia", -7.2575, 112.7521, "Asia/Jakarta"),
        OfflineCity("bangkok", "Bangkok", "Thailand", "SE Asia", 13.7563, 100.5018, "Asia/Bangkok"),
        OfflineCity("tokyo", "Tokyo", "Japan", "East Asia", 35.6762, 139.6503, "Asia/Tokyo"),
        OfflineCity("seoul", "Seoul", "South Korea", "East Asia", 37.5665, 126.9780, "Asia/Seoul"),
        OfflineCity("hongkong", "Hong Kong", "China", "East Asia", 22.3193, 114.1694, "Asia/Hong_Kong"),

        // Americas
        OfflineCity("newyork", "New York", "USA", "Americas", 40.7128, -74.0060, "America/New_York"),
        OfflineCity("chicago", "Chicago", "USA", "Americas", 41.8781, -87.6298, "America/Chicago"),
        OfflineCity("dearborn", "Dearborn", "USA", "Americas", 42.3223, -83.1763, "America/Detroit"),
        OfflineCity("houston", "Houston", "USA", "Americas", 29.7604, -95.3698, "America/Chicago"),
        OfflineCity("dallas", "Dallas", "USA", "Americas", 32.7767, -96.7970, "America/Chicago"),
        OfflineCity("losangeles", "Los Angeles", "USA", "Americas", 34.0522, -118.2437, "America/Los_Angeles"),
        OfflineCity("sanfrancisco", "San Francisco", "USA", "Americas", 37.7749, -122.4194, "America/Los_Angeles"),
        OfflineCity("toronto", "Toronto", "Canada", "Americas", 43.6532, -79.3832, "America/Toronto"),
        OfflineCity("montreal", "Montreal", "Canada", "Americas", 45.5017, -73.5673, "America/Toronto"),
        OfflineCity("vancouver", "Vancouver", "Canada", "Americas", 49.2827, -123.1207, "America/Vancouver"),
        OfflineCity("saopaulo", "Sao Paulo", "Brazil", "Americas", -23.5505, -46.6333, "America/Sao_Paulo"),

        // Sub-Saharan Africa & Oceania
        OfflineCity("lagos", "Lagos", "Nigeria", "Africa", 6.5244, 3.3792, "Africa/Lagos"),
        OfflineCity("nairobi", "Nairobi", "Kenya", "Africa", -1.2921, 36.8219, "Africa/Nairobi"),
        OfflineCity("capetown", "Cape Town", "South Africa", "Africa", -33.9249, 18.4241, "Africa/Johannesburg"),
        OfflineCity("johannesburg", "Johannesburg", "South Africa", "Africa", -26.2041, 28.0473, "Africa/Johannesburg"),
        OfflineCity("sydney", "Sydney", "Australia", "Oceania", -33.8688, 151.2093, "Australia/Sydney"),
        OfflineCity("melbourne", "Melbourne", "Australia", "Oceania", -37.8136, 144.9631, "Australia/Melbourne"),
        OfflineCity("auckland", "Auckland", "New Zealand", "Oceania", -36.8485, 174.7633, "Pacific/Auckland")
    )

    val regions: List<String> = listOf("All", "MENA", "Europe", "South Asia", "SE Asia", "East Asia", "Americas", "Africa", "Oceania", "Central Asia")

    fun search(query: String, region: String = "All"): List<OfflineCity> {
        val clean = query.trim().lowercase(Locale.ROOT)
        return cities.filter { city ->
            val regionOk = region == "All" || city.region.equals(region, ignoreCase = true)
            val queryOk = clean.isEmpty() ||
                city.city.lowercase(Locale.ROOT).contains(clean) ||
                city.country.lowercase(Locale.ROOT).contains(clean) ||
                city.timezoneId.lowercase(Locale.ROOT).contains(clean)
            regionOk && queryOk
        }
    }

    fun suggestedCalculationFor(city: OfflineCity): SuggestedCalculation {
        val country = city.country.lowercase(Locale.ROOT)
        return when {
            country in setOf("saudi arabia", "uae", "qatar", "kuwait", "oman", "bahrain") ->
                SuggestedCalculation(
                    preset = CalculationPreset.UMM_AL_QURA,
                    asr = AsrShadowFactor.STANDARD,
                    reason = "Umm al-Qura method is standard across the Arabian Peninsula."
                )
            country in setOf("pakistan", "india", "bangladesh") ->
                SuggestedCalculation(
                    preset = CalculationPreset.KARACHI,
                    asr = AsrShadowFactor.STANDARD,
                    reason = "Karachi (18° / 18°) is widely used across South Asia."
                )
            country == "egypt" ->
                SuggestedCalculation(
                    preset = CalculationPreset.EGYPTIAN,
                    asr = AsrShadowFactor.STANDARD,
                    reason = "Egyptian General Authority is standard across Egypt."
                )
            country in setOf("usa", "canada") ->
                SuggestedCalculation(
                    preset = CalculationPreset.MOONSIGHTING_COMMITTEE,
                    asr = AsrShadowFactor.STANDARD,
                    reason = "Moonsighting Committee is widely adopted across North America."
                )
            else ->
                SuggestedCalculation(
                    preset = CalculationPreset.MUSLIM_WORLD_LEAGUE,
                    asr = AsrShadowFactor.STANDARD,
                    reason = "Muslim World League is a widely adopted baseline in ${city.region}."
                )
        }
    }
}

@Immutable
data class SuggestedCalculation(
    val preset: CalculationPreset,
    val asr: AsrShadowFactor = AsrShadowFactor.STANDARD,
    val reason: String
)
