package io.github.chicagoist.wmp.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.chicagoist.wmp.data.backup.BackupFileStore
import io.github.chicagoist.wmp.data.backup.BackupJson
import io.github.chicagoist.wmp.domain.backup.BackupFormatException
import io.github.chicagoist.wmp.domain.backup.MergeReport
import io.github.chicagoist.wmp.domain.repository.BackupRepository
import io.github.chicagoist.wmp.R
import io.github.chicagoist.wmp.ui.text.UiText
import io.github.chicagoist.wmp.ui.text.amount
import io.github.chicagoist.wmp.ui.text.res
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
    val message: UiText? = null,
    val error: UiText? = null,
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
                        message = amount(
                            R.plurals.export_done,
                            bundle.customers.size,
                            bundle.customers.size,
                            bundle.vehicles.size,
                            bundle.vinCache.size,
                            bundle.wheelSpecs.size,
                        ),
                    )
                }
            } catch (error: IOException) {
                fail(
                    UiText.Joined(
                        listOf(
                            res(R.string.error_file_write),
                            UiText.Raw(error.message ?: ""),
                        ),
                    ),
                )
            } catch (error: Exception) {
                fail(
                    UiText.Joined(
                        listOf(
                            res(R.string.error_export_failed),
                            UiText.Raw(error.message ?: ""),
                        ),
                    ),
                )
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
                            res(R.string.import_done)
                        } else {
                            res(R.string.import_nothing_new)
                        },
                    )
                }
            } catch (error: BackupFormatException) {
                fail(
                    error.message?.let { message -> UiText.Raw(message) }
                        ?: res(R.string.error_not_a_backup),
                )
            } catch (error: IOException) {
                fail(
                    UiText.Joined(
                        listOf(
                            res(R.string.error_file_read),
                            UiText.Raw(error.message ?: ""),
                        ),
                    ),
                )
            } catch (error: Exception) {
                fail(
                    UiText.Joined(
                        listOf(
                            res(R.string.error_import_failed),
                            UiText.Raw(error.message ?: ""),
                        ),
                    ),
                )
            }
        }
    }

    private fun fail(message: UiText) {
        val text = when (message) {
            is UiText.Joined -> UiText.Joined(
                message.parts.map { part ->
                    if (part is UiText.Raw && part.text.isBlank()) res(R.string.error_unknown) else part
                },
            )

            else -> message
        }
        _state.update { it.copy(busy = false, error = text, message = null) }
    }
}
