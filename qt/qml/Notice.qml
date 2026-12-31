// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
import QtQuick
import QtQuick.Layouts
import QtQuick.Controls as QQC2
import org.kde.kirigami as Kirigami
import com.oniimediaworks.rainbow.ui

/// A notice: info, caution or danger, on an opaque plate with an edge bar and a glyph in the tone's ink. The glyph
/// (circle i, triangle !, octagon) tells the tones apart without colour. The colours are mytop-ui's notice colours,
/// derived from the Kirigami theme this item sits in, so they stay readable on Breeze Light, Breeze Dark and any
/// scheme the person picked. Replaces the Environment Manager's ModeNote and its hard-coded tone colours.
Rectangle {
    id: root

    /// "info", "caution" or "danger".
    property string tone: "info"
    property string title
    property string text
    /// Actions shown under the text (Kirigami.Action or QQC2.Action).
    property list<QtObject> actions
    /// Raise the text floor from 4.5:1 to 7:1.
    property bool highContrast: false

    readonly property alias tones: palette

    Kirigami.Theme.inherit: true
    implicitWidth: Math.min(Tokens.measureBodyMaxWidth + 2 * Tokens.spaceLg, layout.implicitWidth + 2 * Tokens.spaceMd + Tokens.measureNoticeEdge)
    implicitHeight: layout.implicitHeight + 2 * Tokens.spaceMd
    radius: Tokens.cornerCrisp
    color: palette.plate(tone)

    Accessible.role: Accessible.AlertMessage
    Accessible.name: title.length > 0 ? title : text
    Accessible.description: title.length > 0 ? text : ""

    NoticeColors {
        id: palette
        ground: root.Kirigami.Theme.backgroundColor
        overlaySurface: root.Kirigami.Theme.alternateBackgroundColor
        card: root.Kirigami.Theme.backgroundColor
        onSurface: root.Kirigami.Theme.textColor
        onSurfaceMuted: root.Kirigami.Theme.disabledTextColor
        accent: root.Kirigami.Theme.highlightColor
        danger: root.Kirigami.Theme.negativeTextColor
        highContrast: root.highContrast
    }

    Rectangle {
        id: edge
        width: Tokens.measureNoticeEdge
        anchors { left: parent.left; top: parent.top; bottom: parent.bottom }
        radius: root.radius
        color: palette.ink(root.tone)
    }

    RowLayout {
        id: layout
        anchors {
            fill: parent
            leftMargin: Tokens.spaceMd + edge.width
            rightMargin: Tokens.spaceMd
            topMargin: Tokens.spaceMd
            bottomMargin: Tokens.spaceMd
        }
        spacing: Tokens.spaceSm

        Kirigami.Icon {
            Layout.alignment: Qt.AlignTop
            implicitWidth: Kirigami.Units.iconSizes.smallMedium
            implicitHeight: implicitWidth
            source: root.tone === "danger" ? "dialog-error" : root.tone === "caution" ? "dialog-warning" : "dialog-information"
            color: palette.ink(root.tone)
            isMask: true
            Accessible.ignored: true
        }

        ColumnLayout {
            Layout.fillWidth: true
            spacing: Tokens.spaceHair

            QQC2.Label {
                Layout.fillWidth: true
                visible: root.title.length > 0
                text: root.title
                font.weight: Font.DemiBold
                color: palette.ink(root.tone)
                wrapMode: Text.Wrap
            }
            QQC2.Label {
                Layout.fillWidth: true
                visible: root.text.length > 0
                text: root.text
                color: palette.onPlate(root.tone)
                wrapMode: Text.Wrap
                textFormat: Text.PlainText
            }
            RowLayout {
                visible: root.actions.length > 0
                spacing: Tokens.spaceSm
                Repeater {
                    model: root.actions
                    QQC2.Button {
                        required property QtObject modelData
                        action: modelData as QQC2.Action
                    }
                }
            }
        }
    }
}
