#!/bin/sh
# Installs rainbow-ui beside stock Plasma Mobile in a clean alpine:edge container and loads the QML module.
set -eu
arch=$(apk --print-arch); dir=/w/out/$arch
cp "$dir"/*.rsa.pub /etc/apk/keys/
apk add --no-cache plasma-mobile kirigami >/dev/null
apk add --no-cache "$dir"/rainbow-ui-[0-9]*.apk
apk info -L rainbow-ui
find /usr/lib/qt6/qml/com/oniimediaworks/rainbow/ui -name qmldir | grep -q . || { echo "QML module not installed" >&2; exit 1; }
cat > /tmp/load.qml <<'QML'
import QtQuick
import com.oniimediaworks.rainbow.ui as RUi
Item {
    RUi.NoticeColors { id: tones }
    RUi.StatusLabel { tone: "ok"; text: "Connected" }
    Component.onCompleted: { console.log("rainbow-ui:", RUi.Tokens.spaceSm, tones.cautionInk); Qt.quit() }
}
QML
apk add --no-cache qt6-qtdeclarative-dev >/dev/null
qml=$(command -v qml6 || command -v qml || find /usr/lib/qt6 -name qml -type f | head -1)
test -n "$qml" || { echo "no qml runtime found" >&2; exit 1; }
QT_QPA_PLATFORM=offscreen timeout 30 "$qml" /tmp/load.qml 2>&1 | tee /tmp/qml.log || true
grep -q 'rainbow-ui: 8' /tmp/qml.log || { echo "the QML module did not load" >&2; exit 1; }
echo "installed beside stock plasma-mobile"
