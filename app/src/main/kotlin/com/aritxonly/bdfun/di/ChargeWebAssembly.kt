package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.core.application.SessionIdentity
import com.aritxonly.bdfun.core.application.identity
import com.aritxonly.bdfun.ui.canLoadChargeSession

internal fun AppContainer.isCurrentChargeOwner(owner: SessionIdentity): Boolean =
    canLoadChargeSession(owner, sessionController.identity, api.isLoggedIn, api.mid)
