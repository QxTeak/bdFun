package com.aritxonly.bdfun

/**
 * 桌面图标配色入口必须是真实 Activity，不能是 activity-alias。
 * HyperOS 桌面只给真实入口应用主题单色图标，alias 在应用信息里能看到主题图标、桌面却不生效。
 */
class LauncherPink : TermsActivity()

class LauncherBlue : TermsActivity()

class LauncherOrange : TermsActivity()

class LauncherGreen : TermsActivity()

class LauncherLegacy : TermsActivity()
