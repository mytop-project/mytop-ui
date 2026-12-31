// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
//
// Port of notices/src/commonMain/kotlin/dev/droidtop/notices/{ColorMath,NoticeColors,NoticeChecks}.kt. Keep the two
// in step: a change there is a change here, and the parity vectors (tests/notice-vectors.txt) catch a drift.

#include "noticemath.h"

#include <QtGlobal>

#include <algorithm>
#include <cmath>
#include <functional>
#include <limits>
#include <optional>
#include <utility>
#include <vector>

namespace RainbowUi
{
namespace ColorMath
{
int alpha(Argb c)
{
    return int((c >> 24) & 0xFF);
}
int red(Argb c)
{
    return int((c >> 16) & 0xFF);
}
int green(Argb c)
{
    return int((c >> 8) & 0xFF);
}
int blue(Argb c)
{
    return int(c & 0xFF);
}

Argb rgb(int r, int g, int b)
{
    return 0xFF000000u | (Argb(std::clamp(r, 0, 255)) << 16) | (Argb(std::clamp(g, 0, 255)) << 8) | Argb(std::clamp(b, 0, 255));
}

long long roundHalfUp(double x)
{
    if (std::isnan(x)) {
        return 0;
    }
    const double down = std::floor(x);
    return static_cast<long long>(x - down >= 0.5 ? down + 1 : down);
}

static double channel(int v)
{
    const double c = v / 255.0;
    return c <= 0.03928 ? c / 12.92 : std::pow((c + 0.055) / 1.055, 2.4);
}

double luminance(Argb c)
{
    return 0.2126 * channel(red(c)) + 0.7152 * channel(green(c)) + 0.0722 * channel(blue(c));
}

Argb over(Argb fg, Argb bg)
{
    const double a = alpha(fg) / 255.0;
    auto mixc = [a](int f, int b) {
        return int(roundHalfUp(f * a + b * (1 - a)));
    };
    return rgb(mixc(red(fg), red(bg)), mixc(green(fg), green(bg)), mixc(blue(fg), blue(bg)));
}

double ratio(Argb fg, Argb bg)
{
    const double l1 = luminance(over(fg, bg));
    const double l2 = luminance(bg);
    return (std::max(l1, l2) + 0.05) / (std::min(l1, l2) + 0.05);
}

Argb mix(Argb a, Argb b, double t)
{
    auto m = [t](int x, int y) {
        return int(roundHalfUp(x + (y - x) * t));
    };
    return rgb(m(red(a), red(b)), m(green(a), green(b)), m(blue(a), blue(b)));
}

double worstRatio(Argb fg, const QList<Argb> &backgrounds)
{
    double worst = std::numeric_limits<double>::infinity();
    for (Argb bg : backgrounds) {
        worst = std::min(worst, ratio(fg, bg));
    }
    return worst;
}

Argb ensure(Argb fg, const QList<Argb> &backgrounds, double floor)
{
    const Argb flat = over(fg, backgrounds.first());
    if (worstRatio(flat, backgrounds) >= floor) {
        return flat;
    }
    std::optional<Argb> best;
    int bestStep = std::numeric_limits<int>::max();
    Argb closest = flat;
    double closestWorst = worstRatio(flat, backgrounds);
    for (Argb target : {White, Black}) {
        for (int step = 1; step <= 50; ++step) {
            const Argb candidate = mix(flat, target, step / 50.0);
            const double worst = worstRatio(candidate, backgrounds);
            if (worst >= floor) {
                if (step < bestStep) {
                    bestStep = step;
                    best = candidate;
                }
                break;
            }
            if (worst > closestWorst) {
                closestWorst = worst;
                closest = candidate;
            }
        }
    }
    return best.value_or(closest);
}

Argb ensureFill(Argb bg, Argb fg, double floor, Argb target)
{
    if (ratio(fg, bg) >= floor) {
        return bg;
    }
    for (int step = 1; step <= 50; ++step) {
        const Argb candidate = mix(bg, target, step / 50.0);
        if (ratio(fg, candidate) >= floor) {
            return candidate;
        }
    }
    return mix(bg, target, 1.0);
}
} // namespace ColorMath

bool NoticeInputs::isLight() const
{
    return ColorMath::luminance(ground) > 0.4;
}

namespace Hsl
{
void toHsl(Argb c, double out[3])
{
    const double r = ColorMath::red(c) / 255.0;
    const double g = ColorMath::green(c) / 255.0;
    const double b = ColorMath::blue(c) / 255.0;
    const double mx = std::max({r, g, b});
    const double mn = std::min({r, g, b});
    const double l = (mx + mn) / 2;
    if (mx == mn) {
        out[0] = 0.0;
        out[1] = 0.0;
        out[2] = l;
        return;
    }
    const double d = mx - mn;
    const double s = l > 0.5 ? d / (2 - mx - mn) : d / (mx + mn);
    double h;
    if (mx == r) {
        h = (g - b) / d + (g < b ? 6 : 0);
    } else if (mx == g) {
        h = (b - r) / d + 2;
    } else {
        h = (r - g) / d + 4;
    }
    out[0] = h * 60;
    out[1] = s;
    out[2] = l;
}

Argb fromHsl(double h, double s, double l)
{
    if (s == 0.0) {
        const int v = int(ColorMath::roundHalfUp(l * 255));
        return ColorMath::rgb(v, v, v);
    }
    const double q = l < 0.5 ? l * (1 + s) : l + s - l * s;
    const double p = 2 * l - q;
    auto channel = [p, q](double t) {
        if (t < 0) {
            t += 1;
        }
        if (t > 1) {
            t -= 1;
        }
        double c;
        if (t < 1.0 / 6) {
            c = p + (q - p) * 6 * t;
        } else if (t < 1.0 / 2) {
            c = q;
        } else if (t < 2.0 / 3) {
            c = p + (q - p) * (2.0 / 3 - t) * 6;
        } else {
            c = p;
        }
        return int(ColorMath::roundHalfUp(c * 255));
    };
    const double hk = h / 360;
    return ColorMath::rgb(channel(hk + 1.0 / 3), channel(hk), channel(hk - 1.0 / 3));
}

constexpr int Steps = 200;
using Backgrounds = std::function<QList<Argb>(Argb)>;

static std::vector<std::pair<Argb, double>> candidates(Argb base)
{
    double hsl[3];
    toHsl(base, hsl);
    std::vector<std::pair<Argb, double>> out;
    out.reserve(Steps + 1);
    for (int i = 0; i <= Steps; ++i) {
        const double l = double(i) / Steps;
        out.emplace_back(fromHsl(hsl[0], hsl[1], l), l);
    }
    return out;
}

static std::vector<Argb> readableByCloseness(Argb base, double floor, const Backgrounds &backgrounds)
{
    double hsl[3];
    toHsl(base, hsl);
    const double l0 = hsl[2];
    std::vector<std::pair<Argb, double>> kept;
    for (const auto &c : candidates(base)) {
        if (ColorMath::worstRatio(c.first, backgrounds(c.first)) >= floor) {
            kept.push_back(c);
        }
    }
    std::stable_sort(kept.begin(), kept.end(), [l0](const auto &a, const auto &b) {
        return std::abs(a.second - l0) < std::abs(b.second - l0);
    });
    std::vector<Argb> out;
    out.reserve(kept.size());
    for (const auto &k : kept) {
        out.push_back(k.first);
    }
    return out;
}

static Argb withLightness(Argb base, double floor, const Backgrounds &backgrounds)
{
    const auto readable = readableByCloseness(base, floor, backgrounds);
    if (!readable.empty()) {
        return readable.front();
    }
    // maxByOrNull: the first of the best.
    const auto all = candidates(base);
    Argb best = all.front().first;
    double bestWorst = ColorMath::worstRatio(best, backgrounds(best));
    for (std::size_t i = 1; i < all.size(); ++i) {
        const double w = ColorMath::worstRatio(all[i].first, backgrounds(all[i].first));
        if (bestWorst < w) {
            bestWorst = w;
            best = all[i].first;
        }
    }
    return best;
}

static std::optional<Argb> fillFor(Argb base, Argb label, double floor)
{
    double hsl[3];
    toHsl(base, hsl);
    const double sat = std::max(hsl[1], 0.65);
    const bool white = label == ColorMath::White;
    for (int k = 0; k <= Steps; ++k) {
        const int i = white ? Steps - k : k;
        const Argb candidate = fromHsl(hsl[0], sat, double(i) / Steps);
        if (ColorMath::ratio(label, candidate) >= floor) {
            return candidate;
        }
    }
    return std::nullopt;
}
} // namespace Hsl

namespace ColorVision
{
static const double Protanopia[9] = {0.152286, 1.052583, -0.204868, 0.114503, 0.786281, 0.099216, -0.003882, -0.048116, 1.051998};
static const double Deuteranopia[9] = {0.367322, 0.860646, -0.227968, 0.280085, 0.672501, 0.047413, -0.011820, 0.042940, 0.968881};
static const double Tritanopia[9] = {1.255528, -0.076749, -0.178779, -0.078411, 0.930809, 0.147602, 0.004733, 0.691367, 0.303900};

static const Sim Simulations[] = {Sim::Protanopia, Sim::Deuteranopia, Sim::Tritanopia};
static const Sim All[] = {Sim::Normal, Sim::Protanopia, Sim::Deuteranopia, Sim::Tritanopia};

static double linear(int v)
{
    const double c = v / 255.0;
    return c <= 0.04045 ? c / 12.92 : std::pow((c + 0.055) / 1.055, 2.4);
}

static const double *matrix(Sim sim)
{
    switch (sim) {
    case Sim::Protanopia:
        return Protanopia;
    case Sim::Deuteranopia:
        return Deuteranopia;
    case Sim::Tritanopia:
        return Tritanopia;
    case Sim::Normal:
        break;
    }
    return nullptr;
}

void lab(Argb c, Sim sim, double out[3])
{
    double rgb[3] = {linear(ColorMath::red(c)), linear(ColorMath::green(c)), linear(ColorMath::blue(c))};
    if (const double *m = matrix(sim)) {
        double t[3];
        for (int row = 0; row < 3; ++row) {
            t[row] = std::clamp(m[row * 3] * rgb[0] + m[row * 3 + 1] * rgb[1] + m[row * 3 + 2] * rgb[2], 0.0, 1.0);
        }
        rgb[0] = t[0];
        rgb[1] = t[1];
        rgb[2] = t[2];
    }
    const double x = (0.4124 * rgb[0] + 0.3576 * rgb[1] + 0.1805 * rgb[2]) / 0.95047;
    const double y = 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2];
    const double z = (0.0193 * rgb[0] + 0.1192 * rgb[1] + 0.9505 * rgb[2]) / 1.08883;
    auto f = [](double t) {
        return t > 216.0 / 24389 ? std::cbrt(t) : (24389.0 / 27 * t + 16) / 116;
    };
    const double fx = f(x);
    const double fy = f(y);
    const double fz = f(z);
    out[0] = 116 * fy - 16;
    out[1] = 500 * (fx - fy);
    out[2] = 200 * (fy - fz);
}

double lightnessApart(Argb a, Argb b, Sim sim)
{
    double la[3];
    double lb[3];
    lab(a, sim, la);
    lab(b, sim, lb);
    return std::abs(la[0] - lb[0]);
}

constexpr double RadiansToDegrees = 57.29577951308232;

double hueApart(Argb a, Argb b, Sim sim)
{
    double la[3];
    double lb[3];
    lab(a, sim, la);
    lab(b, sim, lb);
    if (std::hypot(la[1], la[2]) < 5 || std::hypot(lb[1], lb[2]) < 5) {
        return 0.0;
    }
    const double ha = std::atan2(la[2], la[1]) * RadiansToDegrees;
    const double hb = std::atan2(lb[2], lb[1]) * RadiansToDegrees;
    const double d = std::fmod(std::abs(ha - hb), 360.0);
    return d > 180 ? 360 - d : d;
}
} // namespace ColorVision

namespace Notice
{
NoticeTones derive(const NoticeInputs &colors, bool highContrast)
{
    namespace m = ColorMath;
    using ColorVision::lightnessApart;
    const double floor = highContrast ? HighContrastFloor : m::TextFloor;
    const Argb ground = colors.ground;
    const QList<Argb> surfaces{ground, colors.overlaySurface, colors.card};

    auto plate = [ground](Argb ink, double k) {
        return m::mix(ground, ink, k);
    };
    auto bodyOn = [&colors, floor](Argb p) {
        return m::ensure(colors.onSurface, {p}, floor);
    };

    const Argb cautionBase = colors.isLight() ? CautionLight : CautionDark;
    const Hsl::Backgrounds cautionSurfaces = [&](Argb ink) {
        QList<Argb> s = surfaces;
        s.append(plate(ink, CautionPlateMix));
        return s;
    };
    const Hsl::Backgrounds dangerSurfaces = [&](Argb ink) {
        QList<Argb> s = surfaces;
        s.append(plate(ink, DangerPlateMix));
        return s;
    };
    auto apart = [](Argb danger, Argb caution) {
        for (auto sim : ColorVision::Simulations) {
            if (!(lightnessApart(danger, caution, sim) >= NearLstar)) {
                return false;
            }
        }
        return true;
    };

    Argb cautionInk = Hsl::withLightness(cautionBase, floor, cautionSurfaces);
    const auto dangerReadable = Hsl::readableByCloseness(colors.danger, floor, dangerSurfaces);
    std::optional<Argb> dangerInk;
    for (Argb d : dangerReadable) {
        if (apart(d, cautionInk)) {
            dangerInk = d;
            break;
        }
    }
    if (!dangerInk) {
        for (Argb caution : Hsl::readableByCloseness(cautionBase, floor, cautionSurfaces)) {
            std::optional<Argb> danger;
            for (Argb d : dangerReadable) {
                if (apart(d, caution)) {
                    danger = d;
                    break;
                }
            }
            if (!danger) {
                continue;
            }
            cautionInk = caution;
            dangerInk = danger;
            break;
        }
    }
    const Argb dangerFinal = dangerInk ? *dangerInk : Hsl::withLightness(colors.danger, floor, dangerSurfaces);
    const Argb cautionPlate = plate(cautionInk, CautionPlateMix);
    const Argb dangerPlate = plate(dangerFinal, DangerPlateMix);

    bool accentNearCaution = false;
    for (auto sim : ColorVision::All) {
        if (lightnessApart(colors.accent, cautionInk, sim) < NearLstar && ColorVision::hueApart(colors.accent, cautionInk, sim) < NearHue) {
            accentNearCaution = true;
            break;
        }
    }
    const Argb infoBase = accentNearCaution ? colors.onSurface : colors.accent;
    const Argb infoPlate = plate(infoBase, InfoPlateMix);
    QList<Argb> infoBackgrounds = surfaces;
    infoBackgrounds.append(infoPlate);
    const Argb infoInk = m::ensure(infoBase, infoBackgrounds, floor);

    Argb fill;
    Argb onFill;
    if (const auto fillWhite = Hsl::fillFor(colors.danger, m::White, floor)) {
        fill = *fillWhite;
        onFill = m::White;
    } else {
        const auto fillBlack = Hsl::fillFor(colors.danger, m::Black, floor);
        fill = fillBlack ? *fillBlack : m::ensureFill(colors.danger, m::Black, floor, m::White);
        onFill = m::Black;
    }

    NoticeTones n;
    n.infoInk = infoInk;
    n.infoPlate = infoPlate;
    n.onInfo = bodyOn(infoPlate);
    n.cautionInk = cautionInk;
    n.cautionPlate = cautionPlate;
    n.onCaution = bodyOn(cautionPlate);
    n.dangerInk = dangerFinal;
    n.dangerPlate = dangerPlate;
    n.onDanger = bodyOn(dangerPlate);
    n.dangerFill = fill;
    n.onDangerFill = onFill;
    n.infoNeutral = accentNearCaution;
    n.muted = m::ensure(colors.onSurfaceMuted, {infoPlate, cautionPlate, dangerPlate}, floor);
    n.separated = dangerInk.has_value();
    return n;
}

static bool reachable(const QList<Argb> &backgrounds, double floor)
{
    for (int v = 0; v <= 255; ++v) {
        const Argb grey = ColorMath::rgb(v, v, v);
        bool all = true;
        for (Argb bg : backgrounds) {
            if (!(ColorMath::ratio(grey, bg) >= floor)) {
                all = false;
                break;
            }
        }
        if (all) {
            return true;
        }
    }
    return false;
}

QStringList unreadable(const NoticeInputs &c, const NoticeTones &n, double floor)
{
    QStringList out;
    const QList<Argb> surfaces{c.ground, c.overlaySurface, c.card};
    auto check = [&](const QString &name, Argb fg, const QList<Argb> &bgs) {
        if (!reachable(bgs, floor)) {
            return;
        }
        for (Argb bg : bgs) {
            const double r = ColorMath::ratio(fg, bg);
            if (r < floor - 0.01) {
                out << QStringLiteral("%1 is %2:1 on %3 (floor %4)").arg(name).arg(r).arg(bg, 8, 16, QLatin1Char('0')).arg(floor);
            }
        }
    };
    check(QStringLiteral("info ink"), n.infoInk, surfaces + QList<Argb>{n.infoPlate});
    check(QStringLiteral("caution ink"), n.cautionInk, surfaces + QList<Argb>{n.cautionPlate});
    check(QStringLiteral("danger ink"), n.dangerInk, surfaces + QList<Argb>{n.dangerPlate});
    check(QStringLiteral("on info"), n.onInfo, {n.infoPlate});
    check(QStringLiteral("on caution"), n.onCaution, {n.cautionPlate});
    check(QStringLiteral("on danger"), n.onDanger, {n.dangerPlate});
    check(QStringLiteral("on danger fill"), n.onDangerFill, {n.dangerFill});
    check(QStringLiteral("muted"), n.muted, {n.infoPlate, n.cautionPlate, n.dangerPlate});
    for (Argb p : {n.infoPlate, n.cautionPlate, n.dangerPlate}) {
        if (ColorMath::alpha(p) != 0xFF) {
            out << QStringLiteral("a plate is not opaque");
        }
    }
    return out;
}

QStringList hueMoved(const NoticeInputs &c, const NoticeTones &n, double tolerance)
{
    QStringList out;
    auto hsl = [](Argb x, int i) {
        double v[3];
        Hsl::toHsl(x, v);
        return v[i];
    };
    auto apart = [](double a, double b) {
        const double d = std::abs(a - b);
        return d > 180 ? 360 - d : d;
    };
    auto keepsHue = [&](Argb x) {
        const double l = hsl(x, 2);
        return l >= 0.04 && l <= 0.96;
    };
    const Argb cautionBase = c.isLight() ? CautionLight : CautionDark;
    if (keepsHue(n.cautionInk) && apart(hsl(n.cautionInk, 0), hsl(cautionBase, 0)) > tolerance) {
        out << QStringLiteral("caution hue moved");
    }
    if (hsl(c.danger, 1) > 0.1 && keepsHue(n.dangerInk) && apart(hsl(n.dangerInk, 0), hsl(c.danger, 0)) > tolerance) {
        out << QStringLiteral("danger hue moved");
    }
    return out;
}

QStringList tooClose(const NoticeTones &n)
{
    QStringList out;
    for (auto sim : ColorVision::Simulations) {
        const double apart = ColorVision::lightnessApart(n.dangerInk, n.cautionInk, sim);
        if (apart < NearLstar - 0.01) {
            out << QStringLiteral("danger and caution are %1 L* apart under simulation %2").arg(apart).arg(int(sim));
        }
    }
    return out;
}
} // namespace Notice
} // namespace RainbowUi
