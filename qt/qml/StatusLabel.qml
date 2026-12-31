// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
import QtQuick
import QtQuick.Layouts
import QtQuick.Controls as QQC2
import org.kde.kirigami as Kirigami
import com.oniimediaworks.rainbow.ui

/// A state as glyph + word, never colour alone (Mech 2026-12-05; ui-design-qa). The word is required: a StatusLabel
/// with no text shows "Unknown" rather than a bare dot. Tones: "ok", "info", "caution", "danger", "neutral", "busy".
/// "busy" shows a running indicator in place of the glyph. Replaces the Environment Manager's status glyphs and
/// IsolationView's state words.
RowLayout {
    id: root

    property string tone: "neutral"
    property string text
    /// A Kirigami icon name to use instead of the tone's own glyph.
    property string iconName

    spacing: Tokens.spaceXs

    Accessible.role: Accessible.StaticText
    Accessible.name: label.text

    NoticeColors {
        id: palette
        ground: root.Kirigami.Theme.backgroundColor
        overlaySurface: root.Kirigami.Theme.alternateBackgroundColor
        card: root.Kirigami.Theme.backgroundColor
        onSurface: root.Kirigami.Theme.textColor
        onSurfaceMuted: root.Kirigami.Theme.disabledTextColor
        accent: root.Kirigami.Theme.highlightColor
        danger: root.Kirigami.Theme.negativeTextColor
    }

    readonly property color inkColor: tone === "ok" ? Kirigami.Theme.positiveTextColor
        : tone === "caution" ? palette.cautionInk
        : tone === "danger" ? palette.dangerInk
        : tone === "info" ? palette.infoInk
        : Kirigami.Theme.textColor

    QQC2.BusyIndicator {
        visible: root.tone === "busy"
        running: visible
        Layout.preferredWidth: Kirigami.Units.iconSizes.small
        Layout.preferredHeight: Kirigami.Units.iconSizes.small
        Accessible.ignored: true
    }

    Kirigami.Icon {
        visible: root.tone !== "busy"
        Layout.preferredWidth: Kirigami.Units.iconSizes.small
        Layout.preferredHeight: Kirigami.Units.iconSizes.small
        source: root.iconName.length > 0 ? root.iconName
            : root.tone === "ok" ? "emblem-ok-symbolic"
            : root.tone === "caution" ? "dialog-warning-symbolic"
            : root.tone === "danger" ? "dialog-error-symbolic"
            : root.tone === "info" ? "dialog-information-symbolic"
            : "emblem-pause-symbolic"
        color: root.inkColor
        isMask: true
        Accessible.ignored: true
    }

    QQC2.Label {
        id: label
        Layout.fillWidth: true
        text: root.text.length > 0 ? root.text : qsTr("Unknown")
        color: root.tone === "neutral" || root.tone === "busy" ? Kirigami.Theme.textColor : root.inkColor
        elide: Text.ElideRight
    }
}
