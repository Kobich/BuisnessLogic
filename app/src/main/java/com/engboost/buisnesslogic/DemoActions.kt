package com.engboost.buisnesslogic

import android.Manifest
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.engboost.buisnesslogic.chat.BusinessChatViewModel
import com.engboost.buisnesslogic.ui.session.SessionChatActions
import com.engboost.buisnesslogic.ui.session.SessionTheme
import com.engboost.buisnesslogic.ui.session.model.SessionAttachment
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun rememberDemoActions(
    model: BusinessChatViewModel,
    lifecycle: Lifecycle,
    isDarkTheme: Boolean,
): SessionChatActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    var recording by remember { mutableStateOf<MediaRecorder?>(null) }
    var output by remember { mutableStateOf<File?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    fun error(message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun finish(send: Boolean) {
        val recorder = recording ?: return
        val file = output
        val id = target
        val success = runCatching { recorder.stop() }.isSuccess
        recorder.release()
        recording = null
        output = null
        if (send && success && file != null && id != null) {
            model.attach(id, context.getString(R.string.session_voice),
                SessionAttachment(file.toUri().toString(), "audio/mp4", isVoice = true))
        } else {
            file?.delete()
            if (send) error(R.string.session_failed)
        }
    }

    fun stopPlayback() {
        player?.release()
        player = null
    }


    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                finish(false)
                stopPlayback()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            finish(false)
            stopPlayback()
        }
    }

    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (!allowed) {
            error(R.string.session_mic)
        } else {
            runCatching {
                val file = File.createTempFile("voice-", ".m4a", context.cacheDir)
                output = file
                val recorder = MediaRecorder(context)
                recording = recorder
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setOutputFile(file)
                recorder.prepare()
                recorder.start()
            }.onFailure {
                finish(false)
                output?.delete()
                error(R.string.session_failed)
            }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = target
        if (uri != null && id != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { if (it.moveToFirst()) it.getString(0) else null }
                    val type = resolver.getType(uri) ?: "*/*"
                    (name ?: context.getString(R.string.session_file)) to SessionAttachment(uri.toString(), type)
                }
            }
            result.onSuccess { (name, attachment) -> model.attach(id, name, attachment) }
                .onFailure { error(R.string.session_error) }
        }
    }

    if (recording != null || player != null) {
        val active = recording != null
        fun cancel() {
            finish(false)
            stopPlayback()
        }
        SessionTheme(isDarkTheme) {
            AlertDialog(
                onDismissRequest = ::cancel,
                title = { Text(stringResource(if (active) R.string.session_recording else R.string.session_voice)) },
                confirmButton = {
                    TextButton(onClick = { if (active) finish(true) else stopPlayback() }) {
                        Text(stringResource(if (active) R.string.session_send else R.string.session_stop))
                    }
                },
                dismissButton = {
                    if (active) TextButton(onClick = ::cancel) { Text(stringResource(android.R.string.cancel)) }
                },
            )
        }
    }

    return SessionChatActions(
        onCreateChat = model::createChat,
        onRenameProfile = model::renameProfile,
        onCloseChat = { model.open(null) },
        onAttach = { target = it; picker.launch(arrayOf("*/*")) },
        onRecord = { target = it; microphone.launch(Manifest.permission.RECORD_AUDIO) },
        onOpenAttachment = { attachment ->
            val uri = Uri.parse(attachment.uri)
            runCatching {
                if (attachment.isVoice) {
                    val audio = MediaPlayer()
                    player = audio
                    audio.setDataSource(context, uri)
                    audio.setOnCompletionListener { stopPlayback() }
                    audio.setOnErrorListener { _, _, _ ->
                        stopPlayback()
                        error(R.string.session_error)
                        true
                    }
                    audio.setOnPreparedListener { it.start() }
                    audio.prepareAsync()
                } else {
                    context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, attachment.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    })
                }
            }.onFailure {
                stopPlayback()
                error(R.string.session_error)
            }
        },
    )
}
