// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
import QtQuick
import QtQuick.Layouts
import QtQuick.Controls as QQC2
import org.kde.kirigami as Kirigami
import com.oniimediaworks.rainbow.ui as RUi

QQC2.ApplicationWindow {
    id: window
    visible: true
    title: "mytop-ui Qt gallery"
    color: Kirigami.Theme.backgroundColor

    QQC2.ScrollView {
        anchors.fill: parent
        contentWidth: availableWidth

        ColumnLayout {
            width: parent.width
            spacing: RUi.Tokens.spaceXl

            Kirigami.Heading { Layout.margins: RUi.Tokens.spaceLg; text: "Notices"; level: 2 }
            Repeater {
                model: [
                    { tone: "info", title: "Updates are ready", text: "Three environments have newer images." },
                    { tone: "caution", title: "Network reach: host network", text: "This environment can reach everything your computer can." },
                    { tone: "danger", title: "Full access", text: "This environment can read and change every file in your home folder." },
                ]
                RUi.Notice {
                    required property var modelData
                    Layout.leftMargin: RUi.Tokens.spaceLg
                    Layout.fillWidth: true
                    Layout.maximumWidth: RUi.Tokens.measureBodyMaxWidth
                    tone: modelData.tone
                    title: modelData.title
                    text: modelData.text
                }
            }

            Kirigami.Heading { Layout.margins: RUi.Tokens.spaceLg; text: "Status"; level: 2 }
            Repeater {
                model: [
                    { tone: "ok", text: "Running" },
                    { tone: "busy", text: "Starting" },
                    { tone: "neutral", text: "Stopped" },
                    { tone: "caution", text: "Needs attention" },
                    { tone: "danger", text: "Failed to start" },
                ]
                RUi.StatusLabel {
                    required property var modelData
                    Layout.leftMargin: RUi.Tokens.spaceLg
                    tone: modelData.tone
                    text: modelData.text
                }
            }

            Kirigami.Heading { Layout.margins: RUi.Tokens.spaceLg; text: "Form controls"; level: 2 }
            RUi.CheckBox { Layout.leftMargin: RUi.Tokens.spaceLg; text: "Start this environment when I log in" }
            RUi.ComboBox { Layout.leftMargin: RUi.Tokens.spaceLg; model: ["No network", "Host network", "Via another environment"] }
            Item { Layout.preferredHeight: RUi.Tokens.spaceXl }
        }
    }
}
