package com.swamendu.incrm

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract

/** Read-only access to names and mobile numbers on the phone. */
data class PhoneContact(val name: String, val phone: String)

object Contacts {

    fun hasPermission(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /**
     * One row per distinct mobile number. The same number often appears on
     * several records, so the number is the key and the first name wins.
     */
    fun read(ctx: Context): List<PhoneContact> {
        if (!hasPermission(ctx)) return emptyList()
        val out = LinkedHashMap<String, PhoneContact>()
        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            ctx.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection, null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx)?.trim().orEmpty()
                    val raw = cursor.getString(numberIdx)?.trim().orEmpty()
                    val digits = Phone.normalise(raw)
                    if (digits.length != 10 || digits[0] !in '6'..'9') continue
                    if (!out.containsKey(digits)) {
                        out[digits] = PhoneContact(name.ifBlank { "Contact" }, raw)
                    }
                }
            }
        }
        return out.values.toList()
    }
}

/**
 * WhatsApp and Maps deep links.
 *
 * A sideloaded app cannot use the WhatsApp Business API — that needs a
 * Meta-verified account and a server. These links open WhatsApp or WhatsApp
 * Business with the message already typed, which works offline.
 */
object Wa {

    data class Template(val label: String, val body: String)

    fun templates(advisor: String): List<Template> {
        val sign = if (advisor.isBlank()) "" else "\n\n— $advisor"
        return listOf(
            Template(
                "First introduction",
                "Namaskar {name} ji,\n\nI am {advisor}. I help families in your area plan " +
                    "their savings, insurance and retirement.\n\nMay I send you a short financial " +
                    "health check-up — 10 questions, two minutes, no cost?" + sign
            ),
            Template(
                "Follow-up",
                "Namaskar {name} ji,\n\nFollowing up on our conversation. You mentioned {spend} " +
                    "of purchases — a good moment to look at protection for the family.\n\n" +
                    "Shall I call this week?" + sign
            ),
            Template(
                "Check-up invitation",
                "Namaskar {name} ji,\n\nYour financial health check-up is ready — 10 questions, " +
                    "2 minutes. It scores life cover, health cover, emergency fund and retirement.\n\n" +
                    "Reply YES and I will walk you through it on a call." + sign
            ),
            Template(
                "Renewal - 30 days ahead",
                "Namaskar {name} ji,\n\nYour policy renews on {renewal}, about a month from now. " +
                    "The premium is {premium} on {mode} mode.\n\nI can collect it or you can pay " +
                    "directly to the insurer. Shall I send the details?" + sign
            ),
            Template(
                "Renewal - 7 days ahead",
                "Namaskar {name} ji,\n\nA short reminder: your policy renews on {renewal}. " +
                    "Premium {premium}, {mode} mode.\n\nIf it is not paid by then the cover stops. " +
                    "Reply here and I will help you pay." + sign
            ),
            Template(
                "Renewal - in grace",
                "Namaskar {name} ji,\n\nYour policy renewal date has passed. It can still be " +
                    "revived within the grace period ending {grace}.\n\nPremium {premium}, {mode} " +
                    "mode. After that the policy lapses and the cover is lost. Shall I help today?" + sign
            ),
            Template(
                "Thank you",
                "Namaskar {name} ji,\n\nThank you for your time today. I have noted what we " +
                    "discussed and will follow up as agreed.\n\nIf anything changes, message me " +
                    "any time." + sign
            )
        )
    }

    fun fill(
        body: String, name: String, advisor: String, spend: String, renewal: String,
        premium: String = "", mode: String = "", grace: String = ""
    ): String =
        body
            .replace("{name}", name.ifBlank { "ji" })
            .replace("{advisor}", advisor.ifBlank { "your advisor" })
            .replace("{spend}", spend.ifBlank { "your recent" })
            .replace("{renewal}", renewal.ifBlank { "the due date" })
            .replace("{premium}", premium.ifBlank { "as per your policy" })
            .replace("{mode}", mode.ifBlank { "your" })
            .replace("{grace}", grace.ifBlank { "the grace period" })

    fun sendUrl(phone: String, text: String): String =
        "https://wa.me/" + Phone.withCountryCode(phone) + "?text=" + android.net.Uri.encode(text)

    fun directionsUrl(address: String): String =
        "https://www.google.com/maps/dir/?api=1&destination=" + android.net.Uri.encode(address)

    fun searchUrl(address: String): String =
        "https://www.google.com/maps/search/?api=1&query=" + android.net.Uri.encode(address)
}
