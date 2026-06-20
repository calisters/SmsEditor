package com.inuka.smseditor

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.Telephony
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AppState {
    object Idle : AppState()
    object Loading : AppState()
    data class Loaded(val record: SmsRecord, val editedBody: String) : AppState()
    data class Error(val message: String) : AppState()
    data class Restored(val address: String) : AppState()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow<AppState>(AppState.Idle)
    val state: StateFlow<AppState> = _state.asStateFlow()

    private var loadedRecord: SmsRecord? = null

    fun loadFile(context: Context, uri: Uri) {
        _state.value = AppState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val stream = context.contentResolver.openInputStream(uri)
                    ?: throw Exception("Cannot open file")
                val record = XmlParser.parse(stream)
                stream.close()
                if (record == null) {
                    _state.value = AppState.Error("No SMS record found in file")
                } else {
                    loadedRecord = record
                    _state.value = AppState.Loaded(record, record.body)
                }
            } catch (e: Exception) {
                _state.value = AppState.Error(e.message ?: "Failed to read file")
            }
        }
    }

    fun updateBody(newBody: String) {
        val current = _state.value
        if (current is AppState.Loaded) {
            _state.value = current.copy(editedBody = newBody)
        }
    }

    fun isDefaultSmsApp(context: Context): Boolean {
        return Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
    }

    fun restore(context: Context) {
        val current = _state.value as? AppState.Loaded ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val uri = SmsRepository.insert(context, current.record, current.editedBody)
            if (uri != null) {
                _state.value = AppState.Restored(current.record.address)
            } else {
                _state.value = AppState.Error("Insert failed. Is this app the default SMS app?")
            }
        }
    }

    fun reset() {
        loadedRecord = null
        _state.value = AppState.Idle
    }
}
