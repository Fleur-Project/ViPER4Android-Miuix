package com.llsl.viper4android.effect

import androidx.compose.runtime.Immutable

@Immutable
enum class AbPreviewSlot {
    A,
    B,
}

@Immutable
enum class AbPreviewEndReason {
    NONE,
    CANCELLED,
    BACKGROUNDED,
    DEVICE_CHANGED,
    ACCEPTED,
}

/**
 * In-memory snapshot for comparing current tuning ([baselineA]) against selected changes ([candidateB]).
 * Never persisted directly to DataStore or Room; live master power always comes from `EffectState.masterEnable`.
 */
@Immutable
data class AbPreviewState(
    val active: Boolean = false,
    val slot: AbPreviewSlot = AbPreviewSlot.A,
    val deviceId: String = "",
    val deviceName: String = "",
    val label: String = "",
    val baselineA: EffectState? = null,
    val candidateB: EffectState? = null,
    val selectedKeys: Set<String> = emptySet(),
    val blockedKeys: Set<String> = emptySet(),
    val endedReason: AbPreviewEndReason = AbPreviewEndReason.NONE,
)

@Immutable
data class AbPreviewTransition(
    val state: AbPreviewState,
    val dispatchState: EffectState? = null,
)

fun selectAbPreviewSlot(
    current: AbPreviewState,
    liveBase: EffectState,
    target: EffectState,
    selectedKeys: Set<String>,
    blockedKeys: Set<String>,
    slot: AbPreviewSlot,
    label: String,
): AbPreviewTransition {
    val effectiveKeys = selectedKeys - blockedKeys
    if (slot == AbPreviewSlot.B && effectiveKeys.isEmpty()) {
        return AbPreviewTransition(state = current, dispatchState = null)
    }

    val sameSession = current.active && current.deviceId == liveBase.activeDeviceId
    val baselineA = if (sameSession && current.baselineA != null) current.baselineA else liveBase
    val candidateB =
        applySelectedEffectGroups(
            base = baselineA,
            target = target,
            selectedKeys = effectiveKeys,
            blockedKeys = blockedKeys,
        ).copy(masterEnable = liveBase.masterEnable)

    val next =
        AbPreviewState(
            active = true,
            slot = slot,
            deviceId = liveBase.activeDeviceId,
            deviceName = liveBase.activeDeviceName,
            label = label,
            baselineA = baselineA,
            candidateB = candidateB,
            selectedKeys = effectiveKeys,
            blockedKeys = blockedKeys,
            endedReason = AbPreviewEndReason.NONE,
        )

    val shouldDispatch =
        when {
            !sameSession -> slot == AbPreviewSlot.B
            current.slot != slot -> true
            slot == AbPreviewSlot.B && current.candidateB != candidateB -> true
            else -> false
        }
    val toDispatch =
        if (shouldDispatch) {
            if (slot == AbPreviewSlot.B) {
                candidateB
            } else {
                baselineA.copy(masterEnable = liveBase.masterEnable)
            }
        } else {
            null
        }
    return AbPreviewTransition(state = next, dispatchState = toDispatch)
}

fun updateAbPreviewSelection(
    current: AbPreviewState,
    liveBase: EffectState,
    target: EffectState,
    selectedKeys: Set<String>,
    blockedKeys: Set<String>,
): AbPreviewTransition {
    if (!current.active) {
        return AbPreviewTransition(state = current, dispatchState = null)
    }
    if (current.deviceId.isNotEmpty() && current.deviceId != liveBase.activeDeviceId) {
        return AbPreviewTransition(
            state = endAbPreviewOnDeviceChange(current, liveBase.activeDeviceId),
            dispatchState = null,
        )
    }
    val effectiveKeys = selectedKeys - blockedKeys
    if (effectiveKeys.isEmpty()) {
        return cancelAbPreview(current, liveBase, AbPreviewEndReason.CANCELLED)
    }
    val baselineA = current.baselineA ?: liveBase
    val candidateB =
        applySelectedEffectGroups(
            base = baselineA,
            target = target,
            selectedKeys = effectiveKeys,
            blockedKeys = blockedKeys,
        ).copy(masterEnable = liveBase.masterEnable)
    val next =
        current.copy(
            candidateB = candidateB,
            selectedKeys = effectiveKeys,
            blockedKeys = blockedKeys,
        )
    val toDispatch =
        if (current.slot == AbPreviewSlot.B && current.candidateB != candidateB) {
            candidateB
        } else {
            null
        }
    return AbPreviewTransition(state = next, dispatchState = toDispatch)
}

fun cancelAbPreview(
    current: AbPreviewState,
    liveBase: EffectState,
    reason: AbPreviewEndReason,
): AbPreviewTransition {
    if (!current.active) {
        return AbPreviewTransition(state = AbPreviewState(), dispatchState = null)
    }
    val toRestore =
        if (current.slot == AbPreviewSlot.B &&
            (current.deviceId.isEmpty() || current.deviceId == liveBase.activeDeviceId)
        ) {
            (current.baselineA ?: liveBase).copy(masterEnable = liveBase.masterEnable)
        } else {
            null
        }
    return AbPreviewTransition(
        state = AbPreviewState(endedReason = reason),
        dispatchState = toRestore,
    )
}

fun endAbPreviewOnDeviceChange(
    current: AbPreviewState,
    newDeviceId: String,
): AbPreviewState {
    if (!current.active || current.deviceId == newDeviceId) return current
    return AbPreviewState(endedReason = AbPreviewEndReason.DEVICE_CHANGED)
}

fun resolveAcceptedAbState(
    current: AbPreviewState,
    liveBase: EffectState,
    target: EffectState,
    selectedKeys: Set<String>,
    blockedKeys: Set<String>,
): EffectState? {
    if (current.active && current.deviceId.isNotEmpty() && current.deviceId != liveBase.activeDeviceId) {
        return null
    }
    val effectiveKeys = selectedKeys - blockedKeys
    if (effectiveKeys.isEmpty()) return null
    return applySelectedEffectGroups(
        base = liveBase,
        target = target,
        selectedKeys = effectiveKeys,
        blockedKeys = blockedKeys,
    )
}

fun effectiveAbAudioState(
    current: AbPreviewState,
    liveBase: EffectState,
): EffectState {
    if (current.active &&
        current.slot == AbPreviewSlot.B &&
        current.candidateB != null &&
        (current.deviceId.isEmpty() || current.deviceId == liveBase.activeDeviceId)
    ) {
        return current.candidateB.copy(masterEnable = liveBase.masterEnable)
    }
    return liveBase
}
