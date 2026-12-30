package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.user.FollowingGroup

data class FollowSettings(val special: Boolean, val groupIds: Set<Long>)

interface AccountCollections {
    suspend fun awaitFollow(mid: Long, request: () -> Unit): Outcome<Unit>
    suspend fun settings(mid: Long): Outcome<FollowSettings>
    suspend fun groups(): Outcome<List<FollowingGroup>>
    suspend fun setSpecial(mid: Long, enabled: Boolean): Outcome<Unit>
    suspend fun setGroups(mid: Long, ids: Set<Long>): Outcome<Unit>
    suspend fun deleteGroup(id: Long): Outcome<Unit>
    suspend fun deleteFolder(folder: com.aritxonly.bdfun.core.model.library.FavoriteFolder): Outcome<Unit>
    suspend fun createGroup(name: String): Outcome<Long>
    suspend fun createFolder(name: String, privateFolder: Boolean): Outcome<Long>
}
