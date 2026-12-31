// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
import QtQuick
import QtQuick.Controls as QQC2
import QtTest
import org.kde.kirigami as Kirigami
import com.oniimediaworks.rainbow.ui as RUi

// The QML side's components through their real QML entry points, offscreen (qt/README.md).
Item {
    id: root
    width: 640
    height: 480

    SystemPalette { id: systemPalette; colorGroup: SystemPalette.Active }

    Component {
        id: noticeComponent
        RUi.Notice { width: 400; title: "Network access off"; text: "This environment has no network." }
    }
    Component {
        id: statusComponent
        RUi.StatusLabel {}
    }
    Component {
        id: formComponent
        Flickable {
            width: 300; height: 200
            contentHeight: 1000
            property alias combo: combo
            RUi.ComboBox { id: combo; y: 50; width: 200; model: ["One", "Two", "Three"] }
        }
    }
    Component {
        id: checkComponent
        RUi.CheckBox { text: "Start when I log in" }
    }

    TestCase {
        name: "Components"
        when: windowShown

        function test_tokensComeFromTheSource() {
            compare(RUi.Tokens.spaceSm, 8)
            compare(RUi.Tokens.measurePadTarget, 48)
            compare(RUi.Tokens.measureRowTitleMin, 140)
        }

        function test_noticeTonesDiffer() {
            const n = createTemporaryObject(noticeComponent, root)
            verify(n)
            n.tone = "info"
            const info = String(n.color) // a copy: a value-type property reads live
            n.tone = "caution"
            const caution = String(n.color) // a copy: a value-type property reads live
            n.tone = "danger"
            const danger = String(n.color) // a copy: a value-type property reads live
            verify(info !== caution, info + " " + caution)
            verify(caution !== danger, caution + " " + danger)
            compare(n.Accessible.name, "Network access off")
            verify(n.implicitHeight > 0)
        }

        function test_noticeColorsAreReadable() {
            const n = createTemporaryObject(noticeComponent, root)
            for (const tone of ["info", "caution", "danger"]) {
                n.tone = tone
                verify(contrast(n.tones.onPlate(tone), n.tones.plate(tone)) >= 4.49, tone)
                verify(contrast(n.tones.ink(tone), n.tones.plate(tone)) >= 4.49, tone)
            }
        }

        function test_statusAlwaysHasAWord() {
            const s = createTemporaryObject(statusComponent, root, { tone: "ok" })
            compare(s.Accessible.name, "Unknown")
            s.text = "Running"
            compare(s.Accessible.name, "Running")
        }

        function test_wheelOverAnUnfocusedComboScrollsTheForm() {
            const form = createTemporaryObject(formComponent, root)
            const combo = form.combo
            combo.currentIndex = 0
            mouseWheel(combo, combo.width / 2, combo.height / 2, 0, -120)
            compare(combo.currentIndex, 0)
            verify(form.contentY > 0)
        }

        function test_checkBoxLabelIsTheSystemTextColourEvenDisabled() {
            const c = createTemporaryObject(checkComponent, root, { enabled: false })
            compare(String(c.contentItem.color), String(systemPalette.windowText))
            verify(c.contentItem.opacity >= 0.6)
        }

        function test_checkBoxToggles() {
            const c = createTemporaryObject(checkComponent, root)
            verify(!c.checked)
            mouseClick(c)
            verify(c.checked)
        }

        // WCAG contrast of two opaque colours.
        function contrast(a, b) {
            function lum(c) {
                function ch(v) { return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4) }
                return 0.2126 * ch(c.r) + 0.7152 * ch(c.g) + 0.0722 * ch(c.b)
            }
            const l1 = lum(a), l2 = lum(b)
            return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05)
        }
    }
}
