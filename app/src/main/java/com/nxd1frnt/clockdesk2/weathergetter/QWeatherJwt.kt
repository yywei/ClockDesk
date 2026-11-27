package com.nxd1frnt.clockdesk2.weathergetter

import android.util.Base64
import com.nxd1frnt.clockdesk2.BuildConfig
import com.nxd1frnt.clockdesk2.utils.Logger
import org.bouncycastle.asn1.ASN1OctetString
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer

/**
 * Builds the Ed25519-signed JWT required by QWeather's API.
 *
 * Token layout (see QWeather "身份认证" docs):
 *   header  {"alg":"EdDSA","kid":<凭据ID>}
 *   payload {"iss":<开发者ID>,"sub":<项目ID>,"iat":now-30,"exp":iat+900}
 *
 * QWeather allows tokens up to 24h; a 15 minute lifetime keeps a leaked token
 * useless quickly, and the token is cached until shortly before it expires so
 * normal refresh cycles (every 30 min) do not re-sign on every request.
 */
object QWeatherJwt {

    private const val TTL_SECONDS = 900L
    private const val CLOCK_SKEW_SECONDS = 30L
    private const val REFRESH_MARGIN_SECONDS = 60L

    @Volatile private var cachedToken: String? = null
    @Volatile private var cachedExpiry: Long = 0L

    /** Returns a valid bearer token, or null when QWeather is not configured. */
    fun tokenOrNull(): String? {
        if (!BuildConfig.QWEATHER_ENABLED) return null
        if (BuildConfig.QWEATHER_PRIVATE_KEY.isBlank()) {
            Logger.e("QWeatherJwt") { "Private key is empty" }
            return null
        }
        val now = System.currentTimeMillis() / 1000
        cachedToken?.let { if (now < cachedExpiry - REFRESH_MARGIN_SECONDS) return it }

        return try {
            val iat = now - CLOCK_SKEW_SECONDS
            val exp = iat + TTL_SECONDS
            val header = """{"alg":"EdDSA","kid":"${BuildConfig.QWEATHER_KID}"}"""
            val payload = """{"iss":"${BuildConfig.QWEATHER_ISS}","sub":"${BuildConfig.QWEATHER_SUB}","iat":$iat,"exp":$exp}"""
            val signingInput = base64Url(header.toByteArray(Charsets.UTF_8)) +
                    "." + base64Url(payload.toByteArray(Charsets.UTF_8))
            val signature = base64Url(sign(signingInput.toByteArray(Charsets.UTF_8)))
            val jwt = "$signingInput.$signature"
            cachedToken = jwt
            cachedExpiry = exp
            jwt
        } catch (e: Exception) {
            Logger.e("QWeatherJwt") { "Failed to sign JWT: ${e.message}" }
            null
        }
    }

    private fun sign(data: ByteArray): ByteArray {
        val signer = Ed25519Signer()
        signer.init(true, Ed25519PrivateKeyParameters(privateSeed(), 0))
        signer.update(data, 0, data.size)
        return signer.generateSignature()
    }

    /**
     * Decodes the PKCS#8 PEM stored in BuildConfig and extracts the 32-byte seed.
     *
     * For Ed25519 the PKCS#8 `privateKey` field is an OCTET STRING that *wraps*
     * another OCTET STRING (`04 22 04 20 <32 bytes seed>`), so taking the outer
     * octets directly would feed BouncyCastle 34 bytes and sign with a wrong key.
     */
    private fun privateSeed(): ByteArray {
        val pem = BuildConfig.QWEATHER_PRIVATE_KEY
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\n", "")
            .replace("\n", "")
            .replace("\r", "")
            .trim()
        val der = Base64.decode(pem, Base64.DEFAULT)
        val info = PrivateKeyInfo.getInstance(der)
        val outer = ASN1OctetString.getInstance(info.privateKey).octets
        return when {
            outer.size == SEED_LENGTH -> outer
            outer.size == SEED_LENGTH + 2 ->
                outer.copyOfRange(2, outer.size)
            else -> runCatching { ASN1OctetString.getInstance(outer).octets }
                .getOrElse { outer.copyOfRange(outer.size - SEED_LENGTH, outer.size) }
        }
    }

    /** JWT uses base64url without padding (android.util keeps API 23 compatibility). */
    private fun base64Url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private const val SEED_LENGTH = 32
}
