package io.github.chicagoist.wmp.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.chicagoist.wmp.data.backup.BackupFileStore
import io.github.chicagoist.wmp.data.backup.BackupJson
import io.github.chicagoist.wmp.domain.backup.BackupFormatException
import io.github.chicagoist.wmp.domain.backup.MergeReport
import io.github.chicagoist.wmp.domain.repository.BackupRepository
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the data screen shows. */
data class BackupUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val report: MergeReport? = null,
)

/**
 * Export and import through the system file picker.
 *
 * The screen never touches a file path: the user picks a document and the app
 * reads or writes that one document. Nothing leaves the phone without the
 * picker.
 */
class BackupViewModel(
    private val repository: BackupRepository,
    private val fileStore: BackupFileStore,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {

    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    /** A name the user can keep or change in the save dialog. */
    fun suggestedFileName(): String =
        "wmp-backup-${now().atZone(ZoneId.systemDefault()).toLocalDate()}.json"

    fun export(uri: Uri) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null, error = null, report = null) }
        viewModelScope.launch {
            try {
                val bundle = repository.export(now())
                fileStore.write(uri, BackupJson.encode(bundle))
                _state.update {
                    it.copy(
                        busy = false,
                        message = "Exported ${bundle.customers.size} customers, " +
                            "${bundle.vehicles.size} vehicles, ${bundle.vinCache.size} VIN records " +
                            "and ${bundle.wheelSpecs.size} wheel values.",
                    )
                }
            } catch (error: IOException) {
                fail("The file could not be written: ${error.message ?: "unknown error"}")
            } catch (error: Exception) {
                fail("The export failed: ${error.message ?: "unknown error"}")
            }
        }
    }

    fun import(uri: Uri) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null, error = null, report = null) }
        viewModelScope.launch {
            try {
                val text = fileStore.read(uri)
                val bundle = BackupJson.decode(text)
                val report = repository.import(bundle)
                _state.update {
                    it.copy(
                        busy = false,
                        report = report,
                        message = if (report.hasChanges) {
                            "Import finished. Nothing was deleted."
                        } else {
                            "Nothing new in this file. Every record is already here."
                        },
                    )
                }
            } catch (error: BackupFormatException) {
                fail(error.message ?: "The file is not a valid backup.")
            } catch (error: IOException) {
                fail("The file could not be read: ${error.message ?: "unknown error"}")
            } catch (error: Exception) {
                fail("The import failed: ${error.message ?: "unknown error"}")
            }
        }
    }

    private fun fail(message: String) {
        _state.update { it.copy(busy = false, error = message, message = null) }
    }
}
