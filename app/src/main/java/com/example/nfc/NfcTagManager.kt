package com.example.nfc

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Build
import java.nio.charset.StandardCharsets

data class NfcScanEvent(
    val tagIdHex: String,
    val tag: Tag?,
    val isHydroTapPayload: Boolean,
    val payloadAmountMl: Int?
)

enum class NfcScanMode {
    LOG_ON_TAP,
    PAIR_EXISTING_TAG,
    WRITE_HYDROTAP_TAG
}

object NfcTagManager {
    const val MIME_HYDROTAP_WATER = "application/vnd.hydrotap.water"
    private const val URI_PREFIX = "hydrotap://drink"

    fun isNfcHardwareAvailable(context: Context): Boolean =
        NfcAdapter.getDefaultAdapter(context) != null

    fun isNfcAdapterEnabled(context: Context): Boolean =
        NfcAdapter.getDefaultAdapter(context)?.isEnabled == true

    fun enableForegroundDispatch(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        if (!adapter.isEnabled) return
        val intent = Intent(activity, activity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val pendingIntent = PendingIntent.getActivity(activity, 0, intent, flags)
        try {
            adapter.enableForegroundDispatch(activity, pendingIntent, null, null)
        } catch (_: Exception) {
            // Gracefully ignore if activity is finishing or NFC service unavailable
        }
    }

    fun disableForegroundDispatch(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        try {
            adapter.disableForegroundDispatch(activity)
        } catch (_: Exception) {
            // Ignore lifecycle teardown race
        }
    }

    fun extractScanEvent(intent: Intent?): NfcScanEvent? {
        if (intent == null) return null
        val action = intent.action ?: return null
        if (action != NfcAdapter.ACTION_NDEF_DISCOVERED &&
            action != NfcAdapter.ACTION_TECH_DISCOVERED &&
            action != NfcAdapter.ACTION_TAG_DISCOVERED
        ) {
            return null
        }

        val tag: Tag? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }

        val tagIdHex = tag?.id?.joinToString("") { byte -> "%02X".format(byte) } ?: ""

        var isHydroTap = false
        var payloadAmount: Int? = null

        val rawMessages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
        }

        rawMessages?.forEach { parcelable ->
            val ndefMsg = parcelable as? NdefMessage ?: return@forEach
            ndefMsg.records.forEach { record ->
                val mime = String(record.type, StandardCharsets.US_ASCII)
                val uri = record.toUri()?.toString()
                if (mime == MIME_HYDROTAP_WATER) {
                    isHydroTap = true
                    val text = String(record.payload, StandardCharsets.UTF_8).trim()
                    payloadAmount = text.toIntOrNull()
                } else if (uri != null && uri.startsWith(URI_PREFIX)) {
                    isHydroTap = true
                    val amountSegment = uri.removePrefix("$URI_PREFIX/").toIntOrNull()
                    if (amountSegment != null) payloadAmount = amountSegment
                }
            }
        }

        if (intent.data?.scheme == "hydrotap" && intent.data?.host == "drink") {
            isHydroTap = true
            val seg = intent.data?.lastPathSegment?.toIntOrNull()
            if (seg != null) payloadAmount = seg
        }

        return NfcScanEvent(
            tagIdHex = tagIdHex,
            tag = tag,
            isHydroTapPayload = isHydroTap,
            payloadAmountMl = payloadAmount
        )
    }

    fun writeHydroTapTag(tag: Tag, bottleSizeMl: Int): Result<Unit> {
        val uriRecord = NdefRecord.createUri("$URI_PREFIX/$bottleSizeMl")
        val mimeRecord = NdefRecord.createMime(
            MIME_HYDROTAP_WATER,
            bottleSizeMl.toString().toByteArray(StandardCharsets.UTF_8)
        )
        val message = NdefMessage(arrayOf(uriRecord, mimeRecord))

        return try {
            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                if (!ndef.isWritable) {
                    ndef.close()
                    return Result.failure(IllegalStateException("This NFC tag is read-only. Use 'Pair Existing Tag' instead!"))
                }
                if (ndef.maxSize < message.toByteArray().size) {
                    ndef.close()
                    return Result.failure(IllegalStateException("NFC tag memory is too small for HydroTap data."))
                }
                ndef.writeNdefMessage(message)
                ndef.close()
                Result.success(Unit)
            } else {
                val formatable = NdefFormatable.get(tag)
                    ?: return Result.failure(IllegalStateException("Tag does not support NDEF writing. Use 'Pair Existing Tag' instead!"))
                formatable.connect()
                formatable.format(message)
                formatable.close()
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
