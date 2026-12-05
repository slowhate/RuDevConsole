package com.slowhate.rustoredevconsole.data.auth

import java.security.KeyFactory
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.time.Instant
import java.util.Base64

object RustoreAuth {

    /** timestamp в формате RFC3339, например 2024-06-18T11:49:08.290Z */
    fun timestamp(): String = Instant.now().toString()

    fun buildSignature(keyId: String, privateKeyBase64: String, timestamp: String): String {
        val pem = privateKeyBase64
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\s".toRegex(), "")

        val key = KeyFactory.getInstance("RSA")
            .generatePrivate(PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)))

        val signer = Signature.getInstance("SHA512withRSA")
        signer.initSign(key)
        signer.update((keyId + timestamp).toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(signer.sign())
    }
}


