// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
import QtQuick
import QtQuick.Controls as QQC2
import org.kde.kirigami as Kirigami

/// A check box whose label colour is the theme's text colour in every Qt Quick Controls style. Some styles build the
/// label from their own colour and ignore the palette, which left dark text on dark panels (the Environment Manager's
/// LavenderCheckBox, merged here). The label wraps instead of being cut.
QQC2.CheckBox {
    id: control

    contentItem: QQC2.Label {
        leftPadding: control.indicator && !control.mirrored ? control.indicator.width + control.spacing : 0
        rightPadding: control.indicator && control.mirrored ? control.indicator.width + control.spacing : 0
        text: control.text
        font: control.font
        color: Kirigami.Theme.textColor
        opacity: control.enabled ? 1 : 0.6
        wrapMode: Text.Wrap
        verticalAlignment: Text.AlignVCenter
    }
}
