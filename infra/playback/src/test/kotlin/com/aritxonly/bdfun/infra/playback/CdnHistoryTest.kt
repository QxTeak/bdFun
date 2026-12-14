package com.aritxonly.bdfun.infra.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import com.aritxonly.bdfun.core.domain.PlaybackAlternates
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
@OptIn(UnstableApi::class)
class CdnHistoryTest {
    private fun uri(value: String) = Uri.parse(value)

    @Test fun requiresEvidenceAndExpiresHostOnlyScores() {
        var now = 1L
        val history = CdnHistory { now }
        val primary = uri("https://primary.invalid/a?secret=one")
        val backup = uri("https://backup.invalid/a?secret=two")
        assertFalse(history.preferBackup(primary, backup))
        history.sample(primary, 100, 1000)
        history.sample(backup, 200, 1000)
        assertTrue(history.preferBackup(uri("https://primary.invalid/other?secret=x"), backup))
        assertFalse(history.preferBackup(primary, uri("https://primary.invalid/other")))
        now += 300_001
        assertFalse(history.preferBackup(primary, backup))
    }

    @Test fun failedBackupIsNotPreferredAndFailureOfPrimaryCanRecover() {
        val history = CdnHistory { 100 }
        val primary = uri("https://primary.invalid/v")
        val backup = uri("https://backup.invalid/v")
        history.sample(primary, 100, 1000)
        history.sample(backup, 200, 1000)
        history.failure(backup)
        assertFalse(history.preferBackup(primary, backup))
        history.sample(backup, 200, 1000)
        history.failure(primary)
        assertTrue(history.preferBackup(primary, backup))
    }

    @Test fun boundedHistoryEvictsOldestAndInvalidSamplesDoNotCreateScores() {
        val history = CdnHistory { 100 }
        val old = uri("https://old.invalid/x")
        val good = uri("https://good.invalid/x")
        history.sample(old, 10, 1000)
        history.sample(good, 100, 1000)
        repeat(64) { history.sample(uri("https://host$it.invalid/x"), 10, 1000) }
        assertFalse(history.preferBackup(old, good))
        history.sample(old, 0, 1000)
        assertFalse(history.preferBackup(old, good))
    }

    @Test fun onlyForegroundPrefersRegisteredBackupAndFailedBackupReturnsToPrimary() {
        val primary = uri("https://history-test-primary.invalid/v?token=1")
        val backup = uri("https://history-test-backup.invalid/v?token=2")
        PlaybackAlternates.register(primary.toString(), backup.toString())
        SharedCdnHistory.instance.sample(primary, 100, 1000)
        SharedCdnHistory.instance.sample(backup, 300, 1000)
        val opened = mutableListOf<Uri>()
        var failBackup = false
        val upstream = DataSource.Factory {
            val data = ByteArrayDataSource(ByteArray(4))
            object : DataSource by data {
                override fun open(spec: DataSpec): Long {
                    opened.add(spec.uri)
                    if (failBackup && spec.uri == backup) throw HttpDataSource.HttpDataSourceException.createForIOException(
                        java.net.ConnectException(), spec, HttpDataSource.HttpDataSourceException.TYPE_OPEN)
                    return data.open(spec)
                }
            }
        }
        val request = DataSpec.Builder().setUri(primary).setLength(2).build()
        val prefetch = AlternateDataSource.Factory(upstream).createDataSource()
        prefetch.open(request)
        prefetch.close()
        assertEquals(primary, opened.removeAt(0))
        val foreground = AlternateDataSource.Factory(NetworkSampleListener { _, _, _ -> false }, upstream)
            .createDataSource()
        failBackup = true
        foreground.open(request)
        foreground.close()
        assertEquals(listOf(backup, primary), opened)
    }
}
