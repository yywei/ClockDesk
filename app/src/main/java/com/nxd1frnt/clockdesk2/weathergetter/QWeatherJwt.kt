package com.nxd1frnt.clockdesk2.weathergetter

import android.content.Context
import android.util.Base64
import com.nxd1frnt.clockdesk2.utils.Logger
import org.bouncycastle.asn1.ASN1OctetString
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer

/**
 * Builds the Ed25519-signed JWT required by QWeather's API from the credentials
 * stored in the app's preferences (see [QWeatherCredentials]).
 *
 * Token layout (see QWeather "身份认证" docs):
 *   header  {"alg":"EdDSA","kid":<凭据ID>}
 *   payload {"iss":<开发者ID>,"sub":<项目ID>,"iat":now-30,"exp":iat+900}
 *
 * A 15 minute lifetime keeps a leaked token useless quickly; the token is cached
 * until shortly before expiry, and the cache is dropped when credentials change.
 */
object QWeatherJwt {

    private const val TTL_SECONDS = 900L
    private const val CLOCK_SKEW_SECONDS = 30L
    private const val REFRESH_MARGIN_SECONDS = 60L
    private const val SEED_LENGTH = 32

    @Volatile private var cachedToken: String? = null
    @Volatile private var cachedExpiry: Long = 0L
    @Volatile private var cachedFingerprint: String = ""

    /** Returns a valid bearer token, or null when QWeather is not configured. */
    fun tokenOrNull(context: Context): String? {
        val prefs = context.getSharedPreferences("ClockDeskPrefs", Context.MODE_PRIVATE)
        if (!QWeatherCredentials.isConfigured(prefs)) return null

        val fingerprint = QWeatherCredentials.fingerprint(prefs)
        val now = System.currentTimeMillis() / 1000
        if (fingerprint == cachedFingerprint) {
            cachedToken?.let { if (now < cachedExpiry - REFRESH_MARGIN_SECONDS) return it }
        }

        return try {
            val iat = now - CLOCK_SKEW_SECONDS
            val exp = iat + TTL_SECONDS
            val header = """{"alg":"EdDSA","kid":"${QWeatherCredentials.kid(prefs)}"}"""
            val payload = """{"iss":"${QWeatherCredentials.iss(prefs)}",""" +
                    """"sub":"${QWeatherCredentials.sub(prefs)}","iat":$iat,"exp":$exp}"""
            val signingInput = base64Url(header.toByteArray(Charsets.UTF_8)) +
                    "." + base64Url(payload.toByteArray(Charsets.UTF_8))
            val jwt = "$signingInput." + base64Url(sign(signingInput.toByteArray(Charsets.UTF_8),
                QWeatherCredentials.privateKey(prefs)))
            cachedToken = jwt
            cachedExpiry = exp
            cachedFingerprint = fingerprint
            jwt
        } catch (e: Exception) {
            Logger.e("QWeatherJwt") { "Failed to sign JWT: ${e.message}" }
            null
        }
    }

    /** Drops the cached token, e.g. after the user edits the credentials. */
    fun invalidate() {
        cachedToken = null
        cachedExpiry = 0L
        cachedFingerprint = ""
    }

    private fun sign(data: ByteArray, privateKeyPem: String): ByteArray {
        val signer = Ed25519Signer()
        signer.init(true, Ed25519PrivateKeyParameters(privateSeed(privateKeyPem), 0))
        signer.update(data, 0, data.size)
        return signer.generateSignature()
    }

    /**
     * Accepts a PEM block or its bare base64 body and extracts the 32-byte seed.
     *
     * For Ed25519 the PKCS#8 `privateKey` field is an OCTET STRING that *wraps*
     * another OCTET STRING (`04 22 04 20 <32 bytes seed>`), so taking the outer
     * octets directly would feed BouncyCastle 34 bytes and sign with a wrong key.
     */
    private fun privateSeed(privateKeyInput: String): ByteArray {
        val body = privateKeyInput
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\n", "")
            .replace("\n", "")
            .replace("\r", "")
            .replace(" ", "")
            .trim()
        val der = Base64.decode(body, Base64.DEFAULT)
        val info = PrivateKeyInfo.getInstance(der)
        val outer = ASN1OctetString.getInstance(info.privateKey).octets
        return when {
            outer.size == SEED_LENGTH -> outer
            outer.size == SEED_LENGTH + 2 -> outer.copyOfRange(2, outer.size)
            else -> runCatching { ASN1OctetString.getInstance(outer).octets }
                .getOrElse { outer.copyOfRange(outer.size - SEED_LENGTH, outer.size) }
        }
    }

    /** JWT uses base64url without padding (android.util keeps API 23 compatibility). */
    private fun base64Url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
}
