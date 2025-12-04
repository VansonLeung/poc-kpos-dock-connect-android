package com.vp.pockposdockconnectapp.kpos.util

import android.util.Base64
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher

/**
 * KPOS Cryptographic Utilities
 * 
 * Handles RSA encryption, decryption, and digital signatures as required by the KPOS API.
 * The KPOS API requires RSA encryption for sensitive data like passwords and
 * RSA signatures for request authentication.
 */
object KPosCrypto {

    private const val RSA_ALGORITHM = "RSA"
    private const val RSA_TRANSFORMATION = "RSA/ECB/PKCS1Padding"
    private const val SIGNATURE_ALGORITHM = "SHA256withRSA"

    // ==========================================================================
    // Key Parsing
    // ==========================================================================

    /**
     * Parse a PEM-formatted public key string
     * 
     * @param pemKey The public key in PEM format (with or without headers)
     * @return PublicKey object
     */
    fun parsePublicKey(pemKey: String): PublicKey {
        val keyContent = pemKey
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("-----BEGIN RSA PUBLIC KEY-----", "")
            .replace("-----END RSA PUBLIC KEY-----", "")
            .replace("\n", "")
            .replace("\r", "")
            .replace(" ", "")

        val keyBytes = Base64.decode(keyContent, Base64.DEFAULT)
        val keySpec = X509EncodedKeySpec(keyBytes)
        val keyFactory = KeyFactory.getInstance(RSA_ALGORITHM)
        return keyFactory.generatePublic(keySpec)
    }

    /**
     * Parse a PEM-formatted private key string
     * 
     * @param pemKey The private key in PEM format (with or without headers)
     * @return PrivateKey object
     */
    fun parsePrivateKey(pemKey: String): PrivateKey {
        val keyContent = pemKey
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("-----BEGIN RSA PRIVATE KEY-----", "")
            .replace("-----END RSA PRIVATE KEY-----", "")
            .replace("\n", "")
            .replace("\r", "")
            .replace(" ", "")

        val keyBytes = Base64.decode(keyContent, Base64.DEFAULT)
        val keySpec = PKCS8EncodedKeySpec(keyBytes)
        val keyFactory = KeyFactory.getInstance(RSA_ALGORITHM)
        return keyFactory.generatePrivate(keySpec)
    }

    // ==========================================================================
    // RSA Encryption/Decryption
    // ==========================================================================

    /**
     * Encrypt data using RSA public key
     * 
     * Used for encrypting sensitive data like managerPassword
     * 
     * @param plainText The data to encrypt
     * @param publicKey The RSA public key
     * @return Base64-encoded encrypted data
     */
    fun encrypt(plainText: String, publicKey: PublicKey): String {
        val cipher = Cipher.getInstance(RSA_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
    }

    /**
     * Encrypt data using RSA public key (from PEM string)
     * 
     * @param plainText The data to encrypt
     * @param publicKeyPem The RSA public key in PEM format
     * @return Base64-encoded encrypted data
     */
    fun encrypt(plainText: String, publicKeyPem: String): String {
        val publicKey = parsePublicKey(publicKeyPem)
        return encrypt(plainText, publicKey)
    }

    /**
     * Decrypt data using RSA private key
     * 
     * @param encryptedBase64 The Base64-encoded encrypted data
     * @param privateKey The RSA private key
     * @return Decrypted plaintext
     */
    fun decrypt(encryptedBase64: String, privateKey: PrivateKey): String {
        val cipher = Cipher.getInstance(RSA_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, privateKey)
        val encryptedBytes = Base64.decode(encryptedBase64, Base64.NO_WRAP)
        val decryptedBytes = cipher.doFinal(encryptedBytes)
        return String(decryptedBytes, Charsets.UTF_8)
    }

    /**
     * Decrypt data using RSA private key (from PEM string)
     * 
     * @param encryptedBase64 The Base64-encoded encrypted data
     * @param privateKeyPem The RSA private key in PEM format
     * @return Decrypted plaintext
     */
    fun decrypt(encryptedBase64: String, privateKeyPem: String): String {
        val privateKey = parsePrivateKey(privateKeyPem)
        return decrypt(encryptedBase64, privateKey)
    }

    // ==========================================================================
    // Digital Signatures
    // ==========================================================================

    /**
     * Generate RSA signature for request body
     * 
     * The KPOS API requires signing the request body for authentication.
     * 
     * @param data The data to sign (typically JSON request body)
     * @param privateKey The RSA private key
     * @return Base64-encoded signature
     */
    fun sign(data: String, privateKey: PrivateKey): String {
        val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
        signature.initSign(privateKey)
        signature.update(data.toByteArray(Charsets.UTF_8))
        val signatureBytes = signature.sign()
        return Base64.encodeToString(signatureBytes, Base64.NO_WRAP)
    }

    /**
     * Generate RSA signature for request body (from PEM string)
     * 
     * @param data The data to sign (typically JSON request body)
     * @param privateKeyPem The RSA private key in PEM format
     * @return Base64-encoded signature
     */
    fun sign(data: String, privateKeyPem: String): String {
        val privateKey = parsePrivateKey(privateKeyPem)
        return sign(data, privateKey)
    }

    /**
     * Verify RSA signature
     * 
     * @param data The original data that was signed
     * @param signatureBase64 The Base64-encoded signature to verify
     * @param publicKey The RSA public key
     * @return true if signature is valid
     */
    fun verify(data: String, signatureBase64: String, publicKey: PublicKey): Boolean {
        val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
        signature.initVerify(publicKey)
        signature.update(data.toByteArray(Charsets.UTF_8))
        val signatureBytes = Base64.decode(signatureBase64, Base64.NO_WRAP)
        return signature.verify(signatureBytes)
    }

    /**
     * Verify RSA signature (from PEM string)
     * 
     * @param data The original data that was signed
     * @param signatureBase64 The Base64-encoded signature to verify
     * @param publicKeyPem The RSA public key in PEM format
     * @return true if signature is valid
     */
    fun verify(data: String, signatureBase64: String, publicKeyPem: String): Boolean {
        val publicKey = parsePublicKey(publicKeyPem)
        return verify(data, signatureBase64, publicKey)
    }

    // ==========================================================================
    // Hash Utilities
    // ==========================================================================

    /**
     * Generate SHA-256 hash of data
     * 
     * @param data The data to hash
     * @return Hex-encoded hash
     */
    fun sha256(data: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(data.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Generate MD5 hash of data
     * 
     * @param data The data to hash
     * @return Hex-encoded hash
     */
    fun md5(data: String): String {
        val digest = MessageDigest.getInstance("MD5")
        val hashBytes = digest.digest(data.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}

/**
 * Extension function to encrypt password for KPOS API
 */
fun String.encryptForKPos(publicKeyPem: String): String {
    return KPosCrypto.encrypt(this, publicKeyPem)
}
