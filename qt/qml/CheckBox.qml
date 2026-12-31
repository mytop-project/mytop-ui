// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
import QtQuick
import QtQuick.Controls as QQC2

/// A check box whose label is drawn in the control's own palette text colour in every Qt Quick Controls style. Some
/// styles build the label from their own theme colour and ignore the palette, which left dark text on dark panels (the
/// Environment Manager's LavenderCheckBox, merged here). On Plasma the palette is the colour scheme, so this is the same
/// colour as Kirigami.Theme.textColor; elsewhere it is the system palette the window is drawn with. The label wraps.
QQC2.CheckBox {
    id: control

    contentItem: QQC2.Label {
        leftPadding: control.indicator && !control.mirrored ? control.indicator.width + control.spacing : 0
        rightPadding: control.indicator && control.mirrored ? control.indicator.width + control.spacing : 0
        text: control.text
        font: control.font
        color: control.palette.windowText
        opacity: control.enabled ? 1 : 0.6
        wrapMode: Text.Wrap
        verticalAlignment: Text.AlignVCenter
    }
}
