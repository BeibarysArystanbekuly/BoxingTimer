package com.example.timerboxing.data.repository

import com.example.timerboxing.R
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import android.util.AtomicFile
import com.example.timerboxing.domain.repository.ProfileRepository
import com.example.timerboxing.domain.repository.UserProfile
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

class FirebaseProfileRepository(
    private val auth: FirebaseAuth,
    private val context: Context,
) : ProfileRepository {
    private fun user() = checkNotNull(auth.currentUser) { context.getString(R.string.sign_in_again_to_edit_your_profile) }

    override val currentProfile: UserProfile
        get() = auth.currentUser?.let {
            UserProfile(it.displayName.orEmpty(), it.email.orEmpty())
        } ?: UserProfile()

    override suspend fun refresh() {
        try {
            user().reload().await()
        } catch (exception: FirebaseAuthInvalidUserException) {
            auth.signOut()
            throw exception
        }
    }

    override suspend fun saveName(name: String) {
        user().updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await()
    }

    override suspend fun savePhoto(uri: String): ByteArray {
        val account = user()
        val bytes = preparePhoto(uri.toUri())
        withContext(Dispatchers.IO) {
            val file = photoFile(account.uid)
            val output = file.startWrite()
            try {
                output.write(bytes)
                file.finishWrite(output)
            } catch (exception: Exception) {
                file.failWrite(output)
                throw exception
            }
        }
        return bytes
    }

    override suspend fun loadPhoto(): ByteArray? {
        val account = user()
        return withContext(Dispatchers.IO) {
            val file = photoFile(account.uid)
            if (file.baseFile.exists() || File(file.baseFile.path + ".bak").exists()) file.readFully() else null
        }
    }

    private fun photoFile(userId: String): AtomicFile {
        val fileName = MessageDigest.getInstance("SHA-256").digest(userId.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return AtomicFile(File(context.noBackupFilesDir, "profile_photos/$fileName.jpg"))
    }

    override suspend fun changeEmail(email: String, currentPassword: String) {
        val account = user()
        account.reauthenticate(EmailAuthProvider.getCredential(checkNotNull(account.email), currentPassword)).await()
        account.verifyBeforeUpdateEmail(email).await()
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String) {
        val account = user()
        account.reauthenticate(EmailAuthProvider.getCredential(checkNotNull(account.email), currentPassword)).await()
        account.updatePassword(newPassword).await()
    }

    private suspend fun preparePhoto(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                val scale = 512f / maxOf(info.size.width, info.size.height).coerceAtLeast(512)
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            require(options.outWidth > 0 && options.outHeight > 0) { context.getString(R.string.choose_a_valid_image) }
            options.inJustDecodeBounds = false
            options.inSampleSize = 1
            while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 512) {
                options.inSampleSize *= 2
            }
            requireNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }) {
                context.getString(R.string.could_not_read_this_photo_choose_another)
            }
        }
        try {
            ByteArrayOutputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }
}
