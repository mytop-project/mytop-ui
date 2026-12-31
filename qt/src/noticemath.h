// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
//
// The notice colours of notices/ (dev.droidtop.notices), in C++ for the Qt side (mytop-project/tracker#1034).
// A line-for-line port of ColorMath, Hsl, ColorVision, NoticeColors.derive and NoticeChecks: the same algorithm on
// plain ARGB values, so a Lavender notice and an OniiDroid notice derive the same colours from the same theme. The
// Kotlin code is the source of truth; tests/notice-vectors.txt holds both to the same inputs (qt/README.md).
#pragma once

#include <QList>
#include <QString>
#include <QStringList>
#include <cstdint>

#include "rainbowui_export.h"

namespace RainbowUi
{
using Argb = std::uint32_t;

namespace ColorMath
{
constexpr double TextFloor = 4.5;
constexpr Argb White = 0xFFFFFFFFu;
constexpr Argb Black = 0xFF000000u;

RAINBOWUI_EXPORT int alpha(Argb c);
RAINBOWUI_EXPORT int red(Argb c);
RAINBOWUI_EXPORT int green(Argb c);
RAINBOWUI_EXPORT int blue(Argb c);
RAINBOWUI_EXPORT Argb rgb(int r, int g, int b);
RAINBOWUI_EXPORT long long roundHalfUp(double x);
RAINBOWUI_EXPORT double luminance(Argb c);
RAINBOWUI_EXPORT Argb over(Argb fg, Argb bg);
RAINBOWUI_EXPORT double ratio(Argb fg, Argb bg);
RAINBOWUI_EXPORT Argb mix(Argb a, Argb b, double t);
RAINBOWUI_EXPORT double worstRatio(Argb fg, const QList<Argb> &backgrounds);
RAINBOWUI_EXPORT Argb ensure(Argb fg, const QList<Argb> &backgrounds, double floor);
RAINBOWUI_EXPORT Argb ensureFill(Argb bg, Argb fg, double floor, Argb target);
}

struct RAINBOWUI_EXPORT NoticeInputs {
    Argb ground = 0;
    Argb overlaySurface = 0;
    Argb card = 0;
    Argb onSurface = 0;
    Argb onSurfaceMuted = 0;
    Argb accent = 0;
    Argb danger = 0;
    bool isLight() const;
};

struct RAINBOWUI_EXPORT NoticeTones {
    Argb infoInk = 0;
    Argb infoPlate = 0;
    Argb onInfo = 0;
    Argb cautionInk = 0;
    Argb cautionPlate = 0;
    Argb onCaution = 0;
    Argb dangerInk = 0;
    Argb dangerPlate = 0;
    Argb onDanger = 0;
    Argb dangerFill = 0;
    Argb onDangerFill = 0;
    bool infoNeutral = false;
    Argb muted = 0;
    bool separated = false;
};

namespace Notice
{
constexpr Argb CautionDark = 0xFFFFC56Bu;
constexpr Argb CautionLight = 0xFF8A5A00u;
constexpr double HighContrastFloor = 7.0;
constexpr double NearLstar = 20.0;
constexpr double NearHue = 30.0;
constexpr double InfoPlateMix = 0.14;
constexpr double CautionPlateMix = 0.20;
constexpr double DangerPlateMix = 0.24;

/// NoticeColors.derive: computed once per palette (it walks a few hundred candidate lightnesses), never per frame.
RAINBOWUI_EXPORT NoticeTones derive(const NoticeInputs &inputs, bool highContrast = false);

/// NoticeChecks: the problems a theme's notice colours have, empty when it passes.
RAINBOWUI_EXPORT QStringList unreadable(const NoticeInputs &c, const NoticeTones &n, double floor);
RAINBOWUI_EXPORT QStringList hueMoved(const NoticeInputs &c, const NoticeTones &n, double tolerance = 3.0);
RAINBOWUI_EXPORT QStringList tooClose(const NoticeTones &n);
}

namespace ColorVision
{
enum class Sim { Normal, Protanopia, Deuteranopia, Tritanopia };
RAINBOWUI_EXPORT void lab(Argb c, Sim sim, double out[3]);
RAINBOWUI_EXPORT double lightnessApart(Argb a, Argb b, Sim sim = Sim::Normal);
RAINBOWUI_EXPORT double hueApart(Argb a, Argb b, Sim sim = Sim::Normal);
}

namespace Hsl
{
RAINBOWUI_EXPORT void toHsl(Argb c, double out[3]);
RAINBOWUI_EXPORT Argb fromHsl(double h, double s, double l);
}
}
