package com.aritxonly.bdfun

internal const val PIP_TOGGLE_ACTION = "com.aritxonly.bdfun.PIP_TOGGLE"

/** 画中画小窗的播放/暂停按钮回调；切换后由页面刷新小窗图标。 */
internal class PipToggleReceiver(private val onToggle: () -> Unit) :
    android.content.BroadcastReceiver() {
    override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) = onToggle()
}

internal fun VideoActivity.registerPipToggleReceiver(receiver: PipToggleReceiver): Boolean =
    runCatching {
        registerReceiver(
            receiver,
            android.content.IntentFilter(PIP_TOGGLE_ACTION),
            android.content.Context.RECEIVER_NOT_EXPORTED,
        )
    }.isSuccess

internal fun VideoActivity.buildPipParams(): android.app.PictureInPictureParams {
    val playing = com.aritxonly.bdfun.ui.BackgroundPlayback.state.value.playback.let {
        it.playWhenReady && !it.ended
    }
    val intent = android.content.Intent(PIP_TOGGLE_ACTION).setPackage(packageName)
    val pending = android.app.PendingIntent.getBroadcast(
        this, 384, intent,
        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
    )
    val action = android.app.RemoteAction(
        android.graphics.drawable.Icon.createWithResource(
            this, if (playing) R.drawable.fs_pause else R.drawable.fs_play,
        ),
        if (playing) "暂停" else "播放",
        if (playing) "暂停播放" else "继续播放",
        pending,
    )
    val builder = android.app.PictureInPictureParams.Builder()
        .setAspectRatio(android.util.Rational(16, 9))
    // 设置里的「画中画播放/暂停按钮」关闭时不挂 RemoteAction。
    if (AppGraph.settings.pipPlayPauseAction) builder.setActions(listOf(action))
    return builder.build()
}

internal fun VideoActivity.createPipToggleReceiver() = PipToggleReceiver {
    AppGraph.discDependencies.playback.togglePlayPause()
    // 状态发布有延迟，稍后按新状态刷新小窗图标。
    window.decorView.postDelayed({ updatePipParams() }, 300)
}

internal fun VideoActivity.updatePipParams() {
    if (isInPictureInPictureMode) runCatching { setPictureInPictureParams(buildPipParams()) }
}
