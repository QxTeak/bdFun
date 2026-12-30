package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.AccountCollections
import com.aritxonly.bdfun.core.domain.FollowSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.withTimeoutOrNull

internal fun followSettings(data: JSONObject): FollowSettings {
    val tags = if (data.isNull("tag")) null else data.getJSONArray("tag")
    val ids = buildSet {
        if (tags != null) for (i in 0 until tags.length()) {
            val id = tags.getLong(i)
            if (id != 0L) add(id)
        }
    }
    return FollowSettings(data.optInt("special") == 1 || -10L in ids, ids)
}

internal fun groupIdsField(ids: Set<Long>) = ids.filter { it != 0L }.joinToString(",").ifEmpty { "0" }

class BiliAccountCollections(private val backend: BiliBackend) : AccountCollections {
    private val api get() = backend.api
    private val device = "?x-bili-device-req-json=" + encodeBiliParameter(
        """{"platform":"web","device":"pc","spmid":"333.1387"}"""
    )

    // 保留各页面自己的登录处理、乐观更新与失败回滚，等真实请求成功再写入标签。
    override suspend fun awaitFollow(mid: Long, request: () -> Unit) = relationResult("关注失败") {
        val result = withTimeoutOrNull(12_000L) {
            backend.followResults.onSubscription { request() }.first { it.first == mid }
        }
        check(result != null) { "未确认关注结果，请刷新后重试" }
        check(result.second) { "关注失败，请重试" }
    }

    override suspend fun settings(mid: Long) = relationResult("关注信息加载失败") {
        followSettings(api.dataRequest("/x/relation", mapOf("fid" to mid.toString())))
    }

    override suspend fun groups() = BiliRelationRepository(backend).followingGroups()

    private suspend fun submit(path: String, vararg fields: Pair<String, String>) = withContext(Dispatchers.IO) {
        check(api.isLoggedIn && api.csrf.isNotBlank()) { "请先登录" }
        api.postRequest(path, mapOf(*fields, "csrf" to api.csrf), tolerateEmptyBody = false)
    }

    override suspend fun setSpecial(mid: Long, enabled: Boolean) = relationResult("特别关注设置失败") {
        val action = if (enabled) "add" else "del"
        submit("/x/relation/tag/special/$action", "fid" to mid.toString())
        Unit
    }

    override suspend fun setGroups(mid: Long, ids: Set<Long>) = relationResult("分组保存失败") {
        submit("/x/relation/tags/addUsers$device", "fids" to mid.toString(), "tagids" to groupIdsField(ids))
        Unit
    }

    override suspend fun deleteGroup(id: Long) = relationResult("删除分组失败") {
        require(id > 0L) { "系统分组不可删除" }
        submit("/x/relation/tag/del$device", "tagid" to id.toString())
        Unit
    }

    override suspend fun deleteFolder(folder: com.aritxonly.bdfun.core.model.library.FavoriteFolder) =
        relationResult("删除收藏夹失败") {
            require(folder.canDelete && folder.id > 0L) { "默认收藏夹不可删除" }
            submit("/x/v3/fav/folder/del", "media_ids" to folder.id.toString(), "platform" to "web")
            Unit
        }

    override suspend fun createGroup(name: String) = relationResult("新建分组失败") {
        submit("/x/relation/tag/create$device", "tag" to name.trim()).getLong("tagid")
    }

    override suspend fun createFolder(name: String, privateFolder: Boolean) = relationResult("新建收藏夹失败") {
        submit("/x/v3/fav/folder/add", "title" to name.trim(), "intro" to "", "cover" to "",
            "privacy" to if (privateFolder) "1" else "0").getLong("id")
    }
}
