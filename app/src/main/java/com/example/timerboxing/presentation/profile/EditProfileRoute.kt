package com.example.timerboxing.presentation.profile

import androidx.compose.runtime.Composable
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import com.example.timerboxing.presentation.analytics.TrackScreenView

@Composable
fun EditProfileRoute(onBack: () -> Unit, model: ProfileViewModel = koinViewModel()) {
    TrackScreenView("edit_profile")
    val state by model.uiState.collectAsStateWithLifecycle()
    var choosingPhoto by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!choosingPhoto) model.refresh()
    }
    val photo = rememberProfilePhoto(state.photo)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { model.savePhoto(it.toString()) }
        choosingPhoto = false
    }
    EditProfileScreen(
        state = state,
        photo = photo,
        onSaveName = model::saveName,
        onChoosePhoto = {
            choosingPhoto = true
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onChangeEmail = model::changeEmail,
        onChangePassword = model::changePassword,
        onClearFeedback = model::clearFeedback,
        onRefresh = model::refresh,
        onBack = onBack,
    )
}

@Composable
internal fun rememberProfilePhoto(bytes: ByteArray?): ImageBitmap? {
    val photo by produceState<ImageBitmap?>(null, bytes) {
        value = withContext(Dispatchers.Default) {
            bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
        }
    }
    return photo
}
