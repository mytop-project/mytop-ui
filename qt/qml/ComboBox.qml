// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
import QtQuick
import QtQuick.Controls as QQC2

/// A combo box the mouse wheel never changes unless it has keyboard focus. Scrolling a long form with the pointer over
/// a combo scrolls the form instead of changing a setting nobody meant to touch (the Environment Manager's
/// PlainComboBox, merged here and made the default). The wheel goes to the nearest Flickable above the combo, or to
/// `scroller` when set.
QQC2.ComboBox {
    id: combo

    wheelEnabled: activeFocus

    /// The Flickable that scrolls when the wheel turns over this combo. Found automatically when left unset.
    property Flickable scroller

    function _flickable() {
        if (scroller) {
            return scroller
        }
        for (let p = combo.parent; p; p = p.parent) {
            if (p instanceof Flickable) {
                return p
            }
        }
        return null
    }

    WheelHandler {
        enabled: !combo.activeFocus
        acceptedDevices: PointerDevice.Mouse | PointerDevice.TouchPad
        onWheel: event => {
            const flick = combo._flickable()
            if (flick) {
                const limit = Math.max(0, flick.contentHeight - flick.height)
                flick.contentY = Math.max(0, Math.min(limit, flick.contentY - event.angleDelta.y))
            }
            event.accepted = true
        }
    }
}
