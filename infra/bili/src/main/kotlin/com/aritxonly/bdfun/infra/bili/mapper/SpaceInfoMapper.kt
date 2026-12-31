package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.core.model.user.UserProfileStats
import com.aritxonly.bdfun.core.model.user.UserProfileExperience
import com.aritxonly.bdfun.core.model.user.UserProfileDecoration
import com.aritxonly.bdfun.core.model.user.ContractLayer
import com.aritxonly.bdfun.core.model.user.ContractResource
import com.aritxonly.bdfun.core.model.user.ContractReward
import com.aritxonly.bdfun.core.model.user.SpaceInfo
import com.aritxonly.bdfun.core.model.user.UserProfile
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.domain.orderedSpaceBanners
import com.aritxonly.bdfun.core.domain.normalizeSpaceBanner
import com.aritxonly.bdfun.infra.bili.biliAvatar as avatar
import com.aritxonly.bdfun.infra.bili.biliImage as image
import org.json.JSONObject

/** 五份成功/可选响应的传输边界；不包含请求、签名或页面状态。 */
internal data class SpacePayloadsDto(
    val info: JSONObject, val stat: JSONObject?, val videos: JSONObject?,
    val nav: JSONObject?, val appSpace: JSONObject?,
)

internal fun mapSpaceInfo(
    payloads: SpacePayloadsDto, likes: Long, parseVideo: (JSONObject) -> VideoItem?,
): SpaceInfo {
    val info = payloads.info
    val videos = payloads.videos
    val nav = payloads.nav
    val vlist = videos?.optJSONObject("list")?.optJSONArray("vlist").objects().orEmpty()
    return SpaceInfo(
        profile = mapSpaceProfile(payloads, likes),
        videos = vlist.mapNotNull(parseVideo),
        videoCount = nav?.optInt("video", 0) ?: vlist.size,
        isFollowed = info.optBoolean("is_followed", false),
        liveRoomId = info.optJSONObject("live_room")?.let {
            if (it.optInt("liveStatus") == 1) it.optLong("roomid").coerceAtLeast(0L) else 0L
        } ?: 0L,
        contract = readContractResource(payloads.appSpace),
    )
}

private fun mapSpaceProfile(payloads: SpacePayloadsDto, likes: Long): UserProfile {
    val info = payloads.info
    val stat = payloads.stat
    val appSpace = payloads.appSpace
    val medal = info.optJSONObject("fans_medal")?.optJSONObject("medal")
    val official = info.optJSONObject("official")
    val (vipStatus, vipLabel) = readSpaceVip(appSpace)
    val charge = readSpaceCharge(appSpace)
    return UserProfile(
        mid = info.l("mid"),
        name = info.s("name"),
        face = avatar(info.s("face"), 200),
        sign = info.s("sign"),
        level = info.optInt("level", 0),
        coins = 0.0,
        vip = vipStatus == 1,
        vipLabel = vipLabel,
        stats = UserProfileStats(
            follower = stat?.l("follower") ?: 0,
            following = stat?.l("following") ?: 0,
            likes = likes,
        ),
        decoration = UserProfileDecoration(
            banner = spaceBannerCandidates(appSpace, info).firstOrNull().orEmpty(),
            bannerFallbacks = spaceBannerCandidates(appSpace, info).drop(1),
            officialTitle = official?.s("title").orEmpty(),
            officialDesc = official?.s("desc").orEmpty(),
            officialType = official?.optInt("type", 0) ?: 0,
            fansMedalName = medal?.s("medal_name").orEmpty(),
            fansMedalLevel = medal?.optInt("level", 0) ?: 0,
            fansMedalColor = medal?.optInt("medal_color", 0) ?: 0,
            chargingCount = charge,
            ipLocation = readSpaceProfileIpLocation(appSpace, info),
        ),
        experience = UserProfileExperience(
            levelExp = info.optLong("level_exp", 0L),
            nextLevelExp = info.optLong("next_level_exp", 0L),
        ),
    )
}

private data class SpaceVipFields(val vipStatus: Int, val vipLabel: String)
private fun readSpaceVip(appSpace: JSONObject?): SpaceVipFields {
    val cardVip = appSpace?.optJSONObject("card")?.optJSONObject("vip")
    val vipStatus = cardVip?.optInt("status", 0)
        ?.takeIf { it > 0 }
        ?: (cardVip?.optInt("vipStatus", 0) ?: 0)
    val vipLabelObj = cardVip?.optJSONObject("label")
    val vipTheme = vipLabelObj?.s("label_theme").orEmpty()
    val vipType = cardVip?.optInt("type", 0)
        ?.takeIf { it > 0 }
        ?: (cardVip?.optInt("vipType", 0) ?: 0)
    val vipLabel = vipLabelObj?.s("text").orEmpty().ifBlank {
        when {
            vipTheme.contains("hundred", ignoreCase = true) -> "百年大会员"
            vipTheme.contains("ten_year", ignoreCase = true) -> "十年大会员"
            vipTheme.contains("ten", ignoreCase = true) -> "十年大会员"
            vipTheme.contains("annual", ignoreCase = true) -> "年度大会员"
            vipType == 2 -> "年度大会员"
            vipStatus == 1 -> "大会员"
            else -> ""
        }
    }
    return SpaceVipFields(vipStatus, vipLabel)
}

internal fun readSpaceCharge(appSpace: JSONObject?): Long {
    val elec = appSpace?.optJSONObject("elec")
    val charge = elec?.l("total")?.takeIf { it > 0L }
        ?: elec?.optJSONArray("list")?.length()?.toLong()?.takeIf { it > 0L }
        ?: 0L
    return charge
}

internal fun spaceBannerCandidates(payload: JSONObject?, info: JSONObject): List<String> {
    val images = payload?.optJSONObject("images")
    val web = info.s("top_photo").ifBlank { info.optJSONObject("card")?.s("top_photo").orEmpty() }
        .ifBlank { info.optJSONObject("space")?.s("top_photo").orEmpty() }
    // 与 PiliPlus 的 TopImage.header 一致：收藏集装扮优先，其次日/夜空间装扮图，
    // 网页版超宽 top_photo 只作最后兜底。
    val collection = normalizeSpaceBanner(spaceCollectionBanner(images))
    return (listOf(collection) + orderedSpaceBanners(
        web, images?.s("imgUrl").orEmpty(), images?.s("night_imgurl").orEmpty(),
    ))
        .filter { it.isNotBlank() }
        .distinct()
        .map(::image)
}

/** `images.collection_top_simple.top.result[]`：取 default_image，没有再退回收藏集封面。 */
internal fun spaceCollectionBanner(images: JSONObject?): String {
    val result = images?.optJSONObject("collection_top_simple")?.optJSONObject("top")
        ?.optJSONArray("result") ?: return ""
    val first = result.optJSONObject(0) ?: return ""
    val defaultImage = first.optJSONObject("item")?.optJSONObject("image")
        ?.let { it.s("default_image").ifBlank { it.s("defaultImage") } }
        .orEmpty()
    return defaultImage.ifBlank { first.s("cover") }
}

/** 官方主页 H5 读顶层 contract_resource.contract_card 决定是否展示原始粉丝卡。 */
internal fun readContractResource(appSpace: JSONObject?): ContractResource? {
    val card = appSpace?.optJSONObject("contract_resource")?.optJSONObject("contract_card") ?: return null
    return ContractResource(
        title = card.s("title").ifBlank { "你触发了神秘契约" },
        subtitle = card.s("subtitle").ifBlank { "成为契约者，见证up主的成长" },
        icon = image(card.s("icon")),
    )
}

/** layer_info 的 data：字段名与官方 9.26.0 ContractDrawer 一致。 */
internal fun mapContractLayer(data: JSONObject): ContractLayer = ContractLayer(
    title = data.s("title"),
    desc = data.s("contract_desc"),
    buttonDesc = data.s("button_desc").ifBlank { "投10硬币签订契约" },
    buttonSucceed = data.s("button_succeed").ifBlank { "签订契约成功" },
    isContracted = data.optBoolean("is_contracted", false),
    rewards = data.optJSONArray("contract_reward").objects().map {
        ContractReward(it.s("title"), it.s("desc"), it.s("remark"))
    },
    rules = data.optJSONArray("rules").objects().flatMap { rule ->
        listOf(rule.s("title")) + (0 until (rule.optJSONArray("desc")?.length() ?: 0))
            .map { rule.optJSONArray("desc")!!.optString(it) }
    }.filter { it.isNotBlank() },
)
/**
 * 主页 IP 属地在带 access_key 的 App 空间响应里，真实位置是
 * `card.space_tag`（及 `space_tag_bottom`）数组中 type=location 的 title，
 * 并不存在 card.ip_location 字段，
 * 只读 ip_location 会恒为空。旧字段保留作兼容兜底，拿不到就为空、页面不占位。
 */
internal fun readSpaceProfileIpLocation(appSpace: JSONObject?, info: JSONObject): String {
    val card = appSpace?.optJSONObject("card")
    val raw = readSpaceTagLocation(card)
        .ifBlank { appSpace?.s("ip_location").orEmpty() }
        .ifBlank { card?.s("ip_location").orEmpty() }
        .ifBlank { info.s("ip_location") }
        .ifBlank { info.optJSONObject("card")?.s("ip_location").orEmpty() }
    return normalizeIpLocation(raw)
}

private fun readSpaceTagLocation(card: JSONObject?): String {
    if (card == null) return ""
    for (key in listOf("space_tag", "space_tag_bottom")) {
        for (tag in card.optJSONArray(key).objects()) {
            if (tag.s("type") == "location") {
                // 官方 BiliHeaderTag 的文案字段名为 text，JSON 侧为 title，双读兼容。
                tag.s("title").ifBlank { tag.s("text") }
                    .takeIf { it.isNotBlank() }?.let { return it }
            }
        }
    }
    return ""
}
