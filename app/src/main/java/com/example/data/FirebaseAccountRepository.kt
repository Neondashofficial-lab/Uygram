package com.example.data

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseNetworkException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class FirebaseAccountProfile(
    val uid: String,
    val name: String,
    val username: String,
    val avatar: String,
    val badge: String,
    val email: String,
)

class UsernameAlreadyTakenException : IllegalArgumentException("Это имя пользователя уже занято.")

class FirebaseAccountRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    suspend fun currentProfile(): FirebaseAccountProfile? {
        val user = auth.currentUser ?: return null
        if (!user.isEmailVerified && user.providerData.none { it.providerId == GoogleAuthProvider.PROVIDER_ID }) {
            auth.signOut()
            return null
        }
        return getProfile(user.uid) ?: throw ProfileSetupRequiredException()
    }

    suspend fun registerWithEmail(
        email: String,
        password: String,
        name: String,
        username: String,
        avatar: String,
        badge: String,
    ) {
        require(password.length >= MIN_PASSWORD_LENGTH) {
            "Пароль должен содержать не менее $MIN_PASSWORD_LENGTH символов."
        }
        normalizeUsername(username)
        val cleanName = name.trim()
        require(cleanName.length in 1..40) { "Имя должно содержать от 1 до 40 символов." }
        require(avatar in UygramConstants.AVATARS) { "Выбран недопустимый аватар." }
        require(badge in UygramConstants.BADGES) { "Выбран недопустимый значок." }
        val authUser = auth.createUserWithEmailAndPassword(email.trim(), password).awaitResult().user
            ?: throw IllegalStateException("Firebase не вернул созданный аккаунт.")

        try {
            authUser.sendEmailVerification().awaitResult()
        } catch (e: Exception) {
            deleteNewAccount(authUser, e)
            auth.signOut()
            throw e
        }
        auth.signOut()
        throw EmailVerificationRequiredException(email.trim())
    }

    suspend fun signInWithEmail(email: String, password: String): FirebaseAccountProfile {
        val user = auth.signInWithEmailAndPassword(email.trim(), password).awaitResult().user
            ?: throw IllegalStateException("Firebase не вернул аккаунт.")
        if (!user.isEmailVerified) {
            try {
                user.sendEmailVerification().awaitResult()
            } finally {
                auth.signOut()
            }
            throw EmailVerificationRequiredException(email.trim())
        }
        return getProfile(user.uid) ?: throw ProfileSetupRequiredException()
    }

    suspend fun completeEmailProfile(
        name: String,
        username: String,
        avatar: String,
        badge: String,
    ): FirebaseAccountProfile {
        val user = auth.currentUser ?: throw IllegalStateException("Войдите в аккаунт ещё раз.")
        if (!user.isEmailVerified) {
            auth.signOut()
            throw EmailVerificationRequiredException(user.email.orEmpty())
        }
        return createProfile(user, name, normalizeUsername(username), avatar, badge)
    }

    suspend fun signInWithGoogle(
        idToken: String,
        name: String,
        username: String,
        avatar: String,
        badge: String,
    ): FirebaseAccountProfile {
        val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).awaitResult()
        val user = result.user ?: throw IllegalStateException("Google не вернул аккаунт.")
        val existingProfile = getProfile(user.uid)
        if (existingProfile != null) return existingProfile

        return try {
            createProfile(
                user = user,
                name = name.ifBlank { user.displayName.orEmpty() },
                username = normalizeUsername(username),
                avatar = avatar,
                badge = badge,
            )
        } catch (e: Exception) {
            if (result.additionalUserInfo?.isNewUser == true) deleteNewAccount(user, e)
            else auth.signOut()
            throw e
        }
    }

    suspend fun sendPasswordReset(email: String) {
        require(email.isNotBlank()) { "Введите адрес электронной почты." }
        auth.sendPasswordResetEmail(email.trim()).awaitResult()
    }

    fun signOut() = auth.signOut()

    private suspend fun createProfile(
        user: FirebaseUser,
        name: String,
        username: String,
        avatar: String,
        badge: String,
    ): FirebaseAccountProfile {
        val cleanName = name.trim()
        require(cleanName.length in 1..40) { "Имя должно содержать от 1 до 40 символов." }
        require(avatar in UygramConstants.AVATARS) { "Выбран недопустимый аватар." }
        require(badge in UygramConstants.BADGES) { "Выбран недопустимый значок." }

        val profile = FirebaseAccountProfile(
            uid = user.uid,
            name = cleanName,
            username = username,
            avatar = avatar,
            badge = badge,
            email = user.email.orEmpty(),
        )
        val usernameRef = firestore.collection(USERNAMES_COLLECTION).document(username)
        val profileRef = firestore.collection(USERS_COLLECTION).document(user.uid)
        firestore.runTransaction { transaction ->
            if (transaction.get(usernameRef).exists()) throw UsernameAlreadyTakenException()
            transaction.set(usernameRef, mapOf("uid" to user.uid))
            transaction.set(
                profileRef,
                mapOf(
                    "uid" to profile.uid,
                    "name" to profile.name,
                    "username" to profile.username,
                    "avatar" to profile.avatar,
                    "badge" to profile.badge,
                    "email" to profile.email,
                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                ),
            )
            profile
        }.awaitResult()
        return profile
    }

    private suspend fun getProfile(uid: String): FirebaseAccountProfile? {
        val snapshot = firestore.collection(USERS_COLLECTION).document(uid).get().awaitResult()
        if (!snapshot.exists()) return null
        return FirebaseAccountProfile(
            uid = uid,
            name = snapshot.getString("name") ?: return null,
            username = snapshot.getString("username") ?: return null,
            avatar = snapshot.getString("avatar") ?: return null,
            badge = snapshot.getString("badge") ?: return null,
            email = snapshot.getString("email").orEmpty(),
        )
    }

    private suspend fun deleteNewAccount(user: FirebaseUser, original: Exception) {
        try {
            user.delete().awaitResult()
        } catch (cleanupError: Exception) {
            original.addSuppressed(cleanupError)
        } finally {
            auth.signOut()
        }
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 8
        const val USERS_COLLECTION = "users"
        const val USERNAMES_COLLECTION = "usernames"

        fun normalizeUsername(rawUsername: String): String {
            val normalized = rawUsername.trim().removePrefix("@").lowercase(Locale.ROOT)
            require(USERNAME_REGEX.matches(normalized)) {
                "Ник должен содержать 3–24 латинских буквы, цифры или знак подчёркивания."
            }
            require(normalized !in RESERVED_USERNAMES) { "Этот ник нельзя использовать." }
            return normalized
        }

        private val USERNAME_REGEX = Regex("[a-z0-9_]{3,24}")
        private val RESERVED_USERNAMES = setOf("admin", "support", "uygram", "system")
    }
}

class EmailVerificationRequiredException(email: String) :
    IllegalStateException("Подтвердите адрес $email по ссылке в письме, затем войдите.")

class ProfileSetupRequiredException :
    IllegalStateException("Адрес подтверждён. Заполните имя и ник, чтобы завершить настройку профиля.")

fun firebaseAuthErrorMessage(error: Exception): String = when (error) {
    is UsernameAlreadyTakenException -> error.message.orEmpty()
    is FirebaseAuthUserCollisionException -> "Аккаунт с этой почтой уже существует. Войдите в него."
    is FirebaseAuthWeakPasswordException -> "Пароль слишком простой. Используйте не менее 8 символов."
    is FirebaseAuthInvalidCredentialsException -> "Проверьте адрес электронной почты и пароль."
    is FirebaseNetworkException -> "Нет связи с Firebase. Проверьте интернет и попробуйте ещё раз."
    else -> error.localizedMessage ?: "Не удалось выполнить операцию с аккаунтом."
}

private suspend fun <T> Task<T>.awaitResult(): T =
    suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (!continuation.isActive) return@addOnCompleteListener
            val error = task.exception
            if (task.isSuccessful) {
                continuation.resume(task.result)
            } else {
                continuation.resumeWithException(error ?: IllegalStateException("Операция Firebase завершилась ошибкой."))
            }
        }
    }
