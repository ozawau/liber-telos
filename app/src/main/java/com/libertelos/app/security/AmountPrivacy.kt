package com.libertelos.app.security

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 金额隐私：开启后首页结余/收入/支出与账户净资产等默认以星号遮盖，
 * 点击眼睛图标临时显示；进程回后台加锁时重新遮盖。
 */
object AmountPrivacy {
    var hideEnabled by mutableStateOf(false)
        private set

    /** 当前是否显示真实金额；[hideEnabled] 为 false 时恒为 true。 */
    var revealed by mutableStateOf(true)
        private set

    val shouldMask: Boolean
        get() = hideEnabled && !revealed

    fun bootstrap(prefs: SecurityPrefs) {
        hideEnabled = prefs.hideAmountsEnabled
        revealed = !hideEnabled
    }

    fun setHideEnabled(prefs: SecurityPrefs, enabled: Boolean) {
        prefs.setHideAmountsEnabled(enabled)
        hideEnabled = enabled
        revealed = !enabled
    }

    fun toggleReveal() {
        if (hideEnabled) revealed = !revealed
    }

    fun conceal() {
        if (hideEnabled) revealed = false
    }
}
