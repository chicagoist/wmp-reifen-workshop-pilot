package io.github.chicagoist.wmp.domain.repository

import io.github.chicagoist.wmp.domain.backup.BackupBundle
import io.github.chicagoist.wmp.domain.backup.MergeReport
import java.time.Instant

/**
 * Reads the whole workshop data as one snapshot and merges a snapshot from
 * another installation.
 *
 * The import never deletes and never runs partly: it is applied in one database
 * transaction.
 */
interface BackupRepository {

    suspend fun export(now: Instant): BackupBundle

    suspend fun import(bundle: BackupBundle): MergeReport
}
