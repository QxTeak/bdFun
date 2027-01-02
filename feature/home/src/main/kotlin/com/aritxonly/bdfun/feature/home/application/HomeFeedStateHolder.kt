package com.aritxonly.bdfun.feature.home.application

import com.aritxonly.bdfun.core.common.*
import com.aritxonly.bdfun.core.application.StateHolder
import com.aritxonly.bdfun.core.application.UiState
import com.aritxonly.bdfun.core.domain.*
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.model.video.RecommendationCursor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

internal data class HomeFeedUiState(
    val videos: List<VideoItem> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val error: AppError? = null,
    val loadMoreError: AppError? = null,
    val endReached: Boolean = false,
    val refreshRequest: Int = 0,
    val scrollRevision: Long = 0,
    val refreshBoundary: Int? = null,
    val filteredPage: Boolean = false,
    val empty: Boolean = false,
) : UiState

/** 这是首页状态模板：不可变 UiState + StateFlow，界面事件只调用这里的动作。 */
internal class HomeFeedStateHolder(private val feed: FeedRepository, private val videos: VideoRepository,
    private val optimizer: com.aritxonly.bdfun.core.application.RecommendationOptimizer? = null,
    private val cache: HomeFeedCache? = null, private val requestTimeoutMs: Long = 12_000,
    private var initialAction: HomeFeedAction = HomeFeedAction.Cold,
    private val source: () -> HomeFeedSource = { HomeFeedSource.App },
) : StateHolder<HomeFeedUiState> {
    private val mutable = MutableStateFlow(HomeFeedUiState())
    override val state: StateFlow<HomeFeedUiState> = mutable.asStateFlow()
    /** 首屏缓存可用或首个当前请求已结算；模式切换只清 loading，不能代替这个状态。 */
    private val mutableFirstScreenReady = MutableStateFlow(false)
    val firstScreenReady: StateFlow<Boolean> = mutableFirstScreenReady.asStateFlow()
    private val firstLoad = Mutex()
    private val exclusions = RecommendationExclusions()
    private var page = 1
    var refreshLimit = Int.MAX_VALUE
    private var remainder = emptyList<VideoItem>()
    private var prefetched = false
    private var prefetchAttempted = false
    private var prefetchInFlight = false
    private fun firstRows(items: List<VideoItem>): List<VideoItem> {
        val unique = items.distinctBy { it.bvid }
        remainder = unique.drop(refreshLimit)
        return unique.take(refreshLimit)
    }
    private var started = false
    private var generation = 0L
    private var closed = false
    private var resetOnRefresh = false
    private var activeSource = source()
    fun modeChanged() {
        if (closed) return
        activeSource = source()
        generation++
        remainder = emptyList()
        prefetched = false
        prefetchAttempted = false
        resetOnRefresh = true
        mutable.update { it.copy(loading = false, refreshing = false, loadingMore = false, endReached = false) }
        if (mutable.value.videos.isEmpty()) requestRefresh()
    }
    private fun alignSource(): Boolean {
        if (source() == activeSource) return false
        modeChanged()
        return true
    }
    fun expose(video: VideoItem, ticket: com.aritxonly.bdfun.core.application.RecommendationTicket) {
        if (!closed) optimizer?.expose(video, ticket)
    }
    fun open(video: VideoItem) { if (!closed) optimizer?.open(video) }
    fun exposureTicket() = optimizer?.ticket()
    private fun current(ticket: Long, mode: com.aritxonly.bdfun.core.application.RecommendationTicket?) =
        ticket == generation && (mode == null || optimizer?.valid(mode) == true)
    fun close() {
        if (closed) return
        closed = true
        generation++
        mutable.update { it.copy(loading = false, refreshing = false, loadingMore = false) }
    }
    private data class Batch(val items: List<VideoItem>, val rawEmpty: Boolean)

    fun requestRefresh() { if (closed) return; mutable.update { it.copy(refreshRequest = it.refreshRequest + 1) } }

    /** 反馈成功先只标记模糊，给用户一个可撤销的窗口；真正过滤交给 [commitDismissed]。 */
    private data class PendingDismiss(
        val video: VideoItem, val creator: Boolean, val category: String?,
        /** 撤销时同步撤回服务端反馈；无法撤回的本地动作可以为空。 */
        val undo: (suspend () -> Outcome<Unit>)? = null,
    )

    /** 可以同时有多张待撤销卡：每张卡各自保留自己的反馈和撤销动作。 */
    private val pendingDismisses = mutableMapOf<String, PendingDismiss>()
    fun dismissRecommendation(
        video: VideoItem, creator: Boolean = false, category: String? = null,
        undo: (suspend () -> Outcome<Unit>)? = null,
    ) {
        if (closed) return
        pendingDismisses[video.bvid] = PendingDismiss(video, creator, category, undo)
        mutable.update { it.filterExcluded() }
    }

    /** 撤销条超时：按原规则把卡从推荐流里排除。 */
    fun commitDismissed() {
        if (closed || pendingDismisses.isEmpty()) return
        val pending = pendingDismisses.values.toList()
        pendingDismisses.clear()
        pending.forEach { exclusions.exclude(it.video, it.creator, it.category) }
        mutable.update { it.filterExcluded() }
    }

    private fun HomeFeedUiState.filterExcluded(): HomeFeedUiState {
        val filtered = videos.filter(exclusions::accepts)
        val boundary = refreshBoundary?.let { videos.take(it).count(exclusions::accepts) }
        return copy(videos = filtered, refreshBoundary = boundary?.takeIf { it in 1 until filtered.size })
    }

    /**
     * 撤销指定卡：先撤回服务端反馈，成功后才算真正恢复；失败保留 pending，用户可重试。
     * 没有服务端动作的本地过滤（如分类本地隐藏）直接恢复。
     */
    suspend fun undoDismissed(bvid: String): Outcome<Unit> {
        if (closed) return Outcome.Success(Unit)
        val pending = pendingDismisses[bvid] ?: return Outcome.Success(Unit)
        val undo = pending.undo
        if (undo == null) {
            pendingDismisses.remove(bvid)
            return Outcome.Success(Unit)
        }
        return try {
            when (val result = undo()) {
                is Outcome.Success -> {
                    pendingDismisses.remove(bvid)
                    result
                }
                is Outcome.Failure -> result
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            Outcome.Failure(AppError.Unknown(error.message ?: "撤销失败，请重试"))
        }
    }

    suspend fun ensureLoaded() = firstLoad.withLock {
        alignSource()
        if (closed || started) return@withLock
        val mode = optimizer?.ticket()
        val ticket = ++generation
        mutable.update { it.copy(loading = true, error = null, loadMoreError = null, empty = false) }
        try {
            if (mutable.value.videos.isEmpty()) {
                val saved = (cache?.read() as? Outcome.Success)?.value.orEmpty().filter(exclusions::accepts)
                if (current(ticket, mode) && saved.isNotEmpty()) {
                    mutable.update { it.copy(videos = saved.take(refreshLimit), loading = false) }
                    mutableFirstScreenReady.value = true
                }
            }
            if (!current(ticket, mode)) return@withLock
            val action = initialAction
            initialAction = HomeFeedAction.Refresh
            when (val result = recommendations(1, action, null)) {
                is Outcome.Failure -> if (current(ticket, mode)) mutable.update { it.copy(error = result.error) }
                is Outcome.Success -> if (current(ticket, mode)) {
                    val distinct = firstRows(result.value.items)
                    if (distinct.isNotEmpty()) {
                        val old = mutable.value.videos
                        val same = old == distinct
                        page = 1
                        started = true
                        prefetchAttempted = false
                        mutable.update {
                            it.copy(videos = if (same) old else distinct, endReached = false)
                        }
                        mutableFirstScreenReady.value = true
                        cache?.write(distinct)
                    } else mutable.update { it.copy(empty = it.videos.isEmpty()) }
                }
            }
        } finally {
            if (current(ticket, mode)) {
                mutable.update { it.copy(loading = false, refreshing = false) }
                if (currentCoroutineContext().isActive) mutableFirstScreenReady.value = true
            }
        }
    }

    suspend fun refresh(action: HomeFeedAction = HomeFeedAction.Refresh) {
        alignSource()
        if (closed || mutable.value.refreshing) return
        val mode = optimizer?.ticket()
        val ticket = ++generation
        prefetchAttempted = false
        mutable.update { it.copy(refreshing = true, loadingMore = false, error = null, loadMoreError = null, filteredPage = false, empty = false) }
        try {
            val (result, appendedPage) = refreshBatch(action, ticket, mode)
            when (result) {
                is Outcome.Failure -> if (current(ticket, mode)) mutable.update { it.copy(error = result.error) }
                is Outcome.Success -> if (current(ticket, mode)) {
                    val knownIds = if (resetOnRefresh) emptySet() else mutable.value.videos.mapTo(HashSet()) { it.bvid }
                    val items = firstRows(result.value.items.filterNot { it.bvid in knownIds })
                    if (result.value.items.isNotEmpty()) {
                        started = true
                        mutable.update { old ->
                            if (resetOnRefresh) page = 1
                            if (appendedPage > 0) page = maxOf(page, appendedPage)
                            val retained = if (resetOnRefresh) emptyList() else old.videos
                            val known = retained.mapTo(HashSet()) { it.bvid }
                            val fresh = items.filter { known.add(it.bvid) }
                            val boundary = when {
                                resetOnRefresh -> null
                                fresh.isNotEmpty() && retained.isNotEmpty() -> fresh.size
                                else -> old.refreshBoundary
                            }
                            resetOnRefresh = false
                            old.copy(videos = if (fresh.isEmpty()) retained else fresh + retained, refreshBoundary = boundary,
                                endReached = if (fresh.isNotEmpty()) false else old.endReached,
                                scrollRevision = old.scrollRevision + 1)
                        }
                        mutableFirstScreenReady.value = true
                        if (items.isNotEmpty()) cache?.write(items)
                    } else mutable.update { it.copy(empty = it.videos.isEmpty()) }
                }
            }
        } finally {
            if (current(ticket, mode)) {
                mutable.update { it.copy(refreshing = false) }
                if (currentCoroutineContext().isActive) mutableFirstScreenReady.value = true
            }
        }
    }

    private suspend fun refreshBatch(
        action: HomeFeedAction, ticket: Long,
        mode: com.aritxonly.bdfun.core.application.RecommendationTicket?,
    ): Pair<Outcome<Batch>, Int> {
        val known = if (resetOnRefresh) emptySet() else mutable.value.videos.mapTo(HashSet()) { it.bvid }
        fun usable(items: List<VideoItem>) = items.filter { it.bvid !in known && exclusions.accepts(it) }.distinctBy { it.bvid }
        val pending = usable(remainder)
        if (pending.isNotEmpty() && (refreshLimit == Int.MAX_VALUE || pending.size >= refreshLimit)) {
            if (!prefetched) kotlinx.coroutines.delay(400)
            if (!current(ticket, mode)) return Outcome.Success(Batch(emptyList(), true)) to 0
            prefetched = false
            return Outcome.Success(Batch(usable(pending), false)) to 0
        }
        val normal = recommendations(1, action)
        if (!current(ticket, mode)) return normal to 0
        if (refreshLimit == Int.MAX_VALUE) return normal to 0
        if (normal is Outcome.Failure) return (if (pending.isEmpty()) normal else Outcome.Success(Batch(usable(pending), false))) to 0
        normal as Outcome.Success
        var candidates = usable(pending + normal.value.items)
        var lastPage = 0
        if (candidates.size < refreshLimit) kotlinx.coroutines.withTimeoutOrNull(minOf(requestTimeoutMs, 2_000L)) {
            for (next in 2..3) {
                val cursor = candidates.firstOrNull()?.recommendationCursor
                    ?: mutable.value.videos.firstOrNull()?.recommendationCursor
                val excludedIds = known + candidates.map { it.bvid }
                val extra = recommendations(next, HomeFeedAction.Append, cursor, excludedIds)
                if (!current(ticket, mode) || extra !is Outcome.Success) break
                lastPage = next
                val combined = usable(candidates + extra.value.items)
                if (combined.size == candidates.size) break
                candidates = combined
                if (candidates.size >= refreshLimit) break
            }
        }
        return Outcome.Success(Batch(candidates, normal.value.rawEmpty)) to lastPage
    }

    suspend fun prefetchRefresh() {
        if (alignSource()) return
        val snapshot = mutable.value
        val first = snapshot.videos.firstOrNull() ?: return
        val cursor = first.recommendationCursor ?: return
        if (closed || !started || snapshot.loading || snapshot.refreshing || snapshot.loadingMore ||
            refreshLimit == Int.MAX_VALUE || prefetchAttempted || prefetchInFlight || remainder.size >= refreshLimit) return
        prefetchAttempted = true
        prefetchInFlight = true
        val ticket = generation
        val mode = optimizer?.ticket()
        try {
            val result = kotlinx.coroutines.withTimeoutOrNull(requestTimeoutMs) {
                feed.recommend(HomeFeedRequest(1, HomeFeedAction.Refresh, cursor, supplement = true, prefetch = true))
            } ?: return
            currentCoroutineContext().ensureActive()
            if (!current(ticket, mode) || result !is Outcome.Success) return
            val known = mutable.value.videos.mapTo(HashSet()) { it.bvid }
            val candidates = (remainder + result.value).filter {
                it.bvid !in known && exclusions.accepts(it) && (!exclusions.hasCategories || it.categoryName.isNotBlank())
            }.distinctBy { it.bvid }
            val ranked = if (mode == null) candidates else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                optimizer.rank(candidates, snapshot.videos, mode)
            }
            if (!current(ticket, mode)) return
            remainder = ranked.filter(exclusions::accepts).take(10)
            prefetched = remainder.size >= refreshLimit
        } finally {
            prefetchInFlight = false
        }
    }

    suspend fun loadMore() {
        if (alignSource()) { requestRefresh(); return }
        val current = mutable.value
        if (closed || current.loadingMore || current.endReached || current.loading || current.refreshing) return
        val mode = optimizer?.ticket()
        val ticket = ++generation
        var next = page + 1
        mutable.update { it.copy(loadingMore = true, loadMoreError = null, filteredPage = false) }
        try {
            var result = recommendations(next, HomeFeedAction.Append)
            var extra = 0
            val initialVideos = mutable.value.videos
            val initialIds by lazy(LazyThreadSafetyMode.NONE) {
                initialVideos.mapTo(HashSet()) { it.bvid }
            }
            while (extra < 2 && optimizer?.state?.value?.enabled == true && current(ticket, mode) &&
                result is Outcome.Success && result.value.items.none { it.bvid !in initialIds }) {
                extra++
                next++
                result = recommendations(next, HomeFeedAction.Append)
            }
            when (result) {
                is Outcome.Failure -> if (current(ticket, mode)) mutable.update { it.copy(loadMoreError = result.error) }
                is Outcome.Success -> if (current(ticket, mode)) {
                    page = next
                    mutable.update { old ->
                        val fresh = if (result.value.items.isEmpty()) emptyList() else {
                            // 额外请求期间可能有卡片被移除；提交时以最新列表为准。
                            val known = if (old.videos === initialVideos) initialIds
                                else old.videos.mapTo(HashSet()) { it.bvid }
                            val freshIds = HashSet<String>()
                            result.value.items.filter { it.bvid !in known && freshIds.add(it.bvid) }
                        }
                        val ended = optimizer?.state?.value?.enabled != true &&
                            (result.value.rawEmpty || (fresh.isEmpty() && exclusions.isEmpty))
                        old.copy(videos = if (fresh.isEmpty()) old.videos else old.videos + fresh,
                            endReached = ended, filteredPage = fresh.isEmpty() && !ended)
                    }
                }
            }
        } finally {
            if (current(ticket, mode)) mutable.update { it.copy(loadingMore = false) }
        }
    }

    private suspend fun recommendations(page: Int, action: HomeFeedAction,
        cursor: RecommendationCursor? = mutable.value.videos.firstOrNull()?.recommendationCursor,
        skipIds: Set<String>? = null): Outcome<Batch> =
        kotlinx.coroutines.withTimeoutOrNull(requestTimeoutMs) { loadRecommendations(HomeFeedRequest(page, action, cursor, supplement = skipIds != null), skipIds) }
            ?: Outcome.Failure(AppError.Network("网络较慢，请稍后重试"))

    private suspend fun loadRecommendations(request: HomeFeedRequest, skipIds: Set<String>?): Outcome<Batch> {
        val items = when (val result = feed.recommend(request)) {
            is Outcome.Failure -> return result
            is Outcome.Success -> result.value
        }
        currentCoroutineContext().ensureActive()
        val eligible = if (skipIds == null) items else items.filter { it.bvid !in skipIds }.distinctBy { it.bvid }
        val candidates = if (exclusions.hasCategories && eligible.any { it.categoryName.isBlank() }) {
            resolveMissingCategories(eligible)
        } else eligible
        val filtered = candidates.filter(exclusions::accepts)
        val mode = optimizer?.ticket()
        val ranked = if (mode == null) filtered else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            optimizer.rank(filtered, mutable.value.videos, mode)
        }
        return Outcome.Success(Batch(ranked, items.isEmpty()))
    }

    private suspend fun resolveMissingCategories(items: List<VideoItem>): List<VideoItem> = coroutineScope {
        val limit = Semaphore(3)
        // 只有缺分类的卡片需要并发请求详情，按原下标等待以保留推荐顺序。
        val pending = items.map { video ->
            if (video.categoryName.isNotBlank()) null else async {
                limit.withPermit {
                    when (val detail = videos.videoDetail(video.bvid)) {
                        is Outcome.Success -> video.copy(extras = video.extras.copy(categoryName = detail.value.tname))
                        is Outcome.Failure -> video
                    }
                }
            }
        }
        items.mapIndexed { index, video -> pending[index]?.await() ?: video }
    }
}
