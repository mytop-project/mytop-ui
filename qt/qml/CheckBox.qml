// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
import QtQuick
import QtQuick.Controls as QQC2

/// A check box whose label is drawn in the system palette's text colour in every Qt Quick Controls style, dimmed when
/// disabled. A style's own theme palette (Basic's, for one) does not follow the system colours, which left dark text on
/// dark panels, and its disabled text colour faded to under 1.5:1 (the Environment Manager's LavenderCheckBox, merged
/// here, and caught by its pixel tests). On Plasma the system palette is the colour scheme, the same colours Kirigami
/// uses. The label wraps.
QQC2.CheckBox {
    id: control

    SystemPalette {
        id: system
        colorGroup: SystemPalette.Active
    }

    palette.windowText: system.windowText

    contentItem: QQC2.Label {
        leftPadding: control.indicator && !control.mirrored ? control.indicator.width + control.spacing : 0
        rightPadding: control.indicator && control.mirrored ? control.indicator.width + control.spacing : 0
        text: control.text
        font: control.font
        color: system.windowText
        opacity: control.enabled ? 1 : 0.6
        wrapMode: Text.Wrap
        verticalAlignment: Text.AlignVCenter
    }
}
