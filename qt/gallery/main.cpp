// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
//
// rainbowui-gallery [--screenshot FILE] [--width W] [--height H]
// Shows every component of mytop-ui's Qt side. With --screenshot it renders one frame, saves it and exits (CI runs it
// offscreen).
#include <QCommandLineParser>
#include <QGuiApplication>
#include <QQmlApplicationEngine>
#include <QQuickWindow>
#include <QTimer>

int main(int argc, char **argv)
{
    QGuiApplication app(argc, argv);
    app.setApplicationName(QStringLiteral("rainbowui-gallery"));

    QCommandLineParser args;
    args.addHelpOption();
    const QCommandLineOption shot(QStringLiteral("screenshot"), QStringLiteral("Save one frame to FILE and exit."), QStringLiteral("FILE"));
    const QCommandLineOption width(QStringLiteral("width"), QStringLiteral("Window width."), QStringLiteral("W"), QStringLiteral("720"));
    const QCommandLineOption height(QStringLiteral("height"), QStringLiteral("Window height."), QStringLiteral("H"), QStringLiteral("900"));
    args.addOptions({shot, width, height});
    args.process(app);

    QQmlApplicationEngine engine;
    engine.addImportPath(QStringLiteral(RAINBOWUI_BUILD_QML_DIR));
    engine.setInitialProperties({{QStringLiteral("width"), args.value(width).toInt()}, {QStringLiteral("height"), args.value(height).toInt()}});
    engine.loadFromModule("com.oniimediaworks.rainbow.ui.gallery", "Gallery");
    if (engine.rootObjects().isEmpty()) {
        return 1;
    }
    auto *window = qobject_cast<QQuickWindow *>(engine.rootObjects().constFirst());
    if (!window) {
        return 1;
    }
    if (args.isSet(shot)) {
        const QString file = args.value(shot);
        // Two seconds lets icons load and layouts settle before the frame is taken.
        QTimer::singleShot(2000, window, [window, file] {
            const QImage image = window->grabWindow();
            QCoreApplication::exit(image.save(file) ? 0 : 2);
        });
    }
    return app.exec();
}
