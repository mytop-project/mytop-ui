// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
//
// The C++ notice colours: the same checks notices/NoticeColorsTest.kt runs, over every palette in notice-inputs.txt,
// and, when CI hands in the Kotlin output (NOTICE_VECTORS), the same colours as the Kotlin implementation.

#include <QFile>
#include <cmath>
#include <cstdlib>
#include <QHash>
#include <QRegularExpression>
#include <QTest>

#include "noticemath.h"

using namespace RainbowUi;

namespace
{
struct Case {
    QString name;
    NoticeInputs in;
    bool high = false;
};

Argb hex(const QString &s)
{
    bool ok = false;
    const Argb v = s.toUInt(&ok, 16);
    Q_ASSERT(ok);
    return v;
}

QList<Case> readInputs()
{
    QFile f(QStringLiteral(NOTICE_INPUTS));
    if (!f.open(QIODevice::ReadOnly | QIODevice::Text)) {
        qFatal("cannot read %s", NOTICE_INPUTS);
    }
    QList<Case> out;
    while (!f.atEnd()) {
        const QString line = QString::fromUtf8(f.readLine()).trimmed();
        if (line.isEmpty() || line.startsWith(QLatin1Char('#'))) {
            continue;
        }
        const QStringList p = line.split(QRegularExpression(QStringLiteral("\\s+")));
        Case c;
        c.name = p[0];
        c.in.ground = hex(p[1]);
        c.in.overlaySurface = hex(p[2]);
        c.in.card = hex(p[3]);
        c.in.onSurface = hex(p[4]);
        c.in.onSurfaceMuted = hex(p[5]);
        c.in.accent = hex(p[6]);
        c.in.danger = hex(p[7]);
        c.high = p[8] == QLatin1String("1");
        out << c;
    }
    return out;
}

QString line(const QString &name, const NoticeTones &n)
{
    QStringList parts{name};
    for (Argb c : {n.infoInk, n.infoPlate, n.onInfo, n.cautionInk, n.cautionPlate, n.onCaution, n.dangerInk, n.dangerPlate, n.onDanger, n.dangerFill,
                   n.onDangerFill, n.muted}) {
        parts << QStringLiteral("%1").arg(c, 8, 16, QLatin1Char('0')).toUpper();
    }
    parts << QString::number(n.infoNeutral ? 1 : 0) << QString::number(n.separated ? 1 : 0);
    return parts.join(QLatin1Char(' '));
}
}

class TestNoticeMath : public QObject
{
    Q_OBJECT

private Q_SLOTS:
    void contrastIsWcag()
    {
        QCOMPARE(qRound(ColorMath::ratio(ColorMath::White, ColorMath::Black) * 100), 2100);
        QCOMPARE(ColorMath::ratio(0xFF777777u, 0xFF777777u), 1.0);
    }

    void roundsHalfUpLikeJava()
    {
        QCOMPARE(ColorMath::roundHalfUp(0.5), 1LL);
        QCOMPARE(ColorMath::roundHalfUp(0.49999999999999994), 0LL);
        QCOMPARE(ColorMath::roundHalfUp(-0.5), 0LL);
        QCOMPARE(ColorMath::roundHalfUp(2.5), 3LL);
    }

    void hslRoundTrips()
    {
        for (Argb c : {0xFFFFC56Bu, 0xFF8A5A00u, 0xFFFFB4ABu, 0xFF1A5FB4u}) {
            double hsl[3];
            Hsl::toHsl(c, hsl);
            const Argb back = Hsl::fromHsl(hsl[0], hsl[1], hsl[2]);
            QVERIFY(std::abs(ColorMath::red(c) - ColorMath::red(back)) <= 1);
            QVERIFY(std::abs(ColorMath::green(c) - ColorMath::green(back)) <= 1);
            QVERIFY(std::abs(ColorMath::blue(c) - ColorMath::blue(back)) <= 1);
        }
    }

    void everyPaletteReads_data()
    {
        QTest::addColumn<int>("index");
        const auto cases = readInputs();
        for (int i = 0; i < cases.size(); ++i) {
            QTest::newRow(qPrintable(cases[i].name)) << i;
        }
    }

    void everyPaletteReads()
    {
        QFETCH(int, index);
        const Case c = readInputs().at(index);
        const NoticeTones n = Notice::derive(c.in, c.high);
        const double floor = c.high ? Notice::HighContrastFloor : ColorMath::TextFloor;
        QCOMPARE(Notice::unreadable(c.in, n, floor), QStringList());
        QCOMPARE(Notice::hueMoved(c.in, n), QStringList());
        if (n.separated) {
            QCOMPARE(Notice::tooClose(n), QStringList());
        }
    }

    void cautionIsTheFixedAmberOnADarkGround()
    {
        NoticeInputs dark{0xFF000000u, 0xFF1C2027u, 0xFF1A1A1Au, 0xFFFFFFFFu, 0xFF8A93A1u, 0xFF8AB4FFu, 0xFFFFB4ABu};
        QCOMPARE(Notice::derive(dark).cautionInk, Notice::CautionDark);
        QVERIFY(!Notice::derive(dark).infoNeutral);
        dark.accent = 0xFFFFB84Du;
        QVERIFY(Notice::derive(dark).infoNeutral);
    }

    void sameColoursAsKotlin()
    {
        const QByteArray path = qgetenv("NOTICE_VECTORS");
        if (path.isEmpty()) {
            QSKIP("NOTICE_VECTORS is not set (CI sets it to the Kotlin output)");
        }
        QFile f(QString::fromLocal8Bit(path));
        QVERIFY2(f.open(QIODevice::ReadOnly | QIODevice::Text), path.constData());
        QHash<QString, QString> kotlin;
        while (!f.atEnd()) {
            const QString l = QString::fromUtf8(f.readLine()).trimmed();
            if (!l.isEmpty()) {
                kotlin.insert(l.section(QLatin1Char(' '), 0, 0), l);
            }
        }
        const auto cases = readInputs();
        QCOMPARE(kotlin.size(), cases.size());
        for (const Case &c : cases) {
            QCOMPARE(line(c.name, Notice::derive(c.in, c.high)), kotlin.value(c.name));
        }
    }
};

QTEST_GUILESS_MAIN(TestNoticeMath)
#include "tst_noticemath.moc"
