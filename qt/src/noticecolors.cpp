// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only

#include "noticecolors.h"

#include <QHash>
#include <algorithm>
#include <iterator>
#include <QMutex>
#include <QMutexLocker>

using RainbowUi::Argb;

namespace
{
// Every notice on a page binds the same theme, so one derivation serves them all. Small: a theme change adds one
// entry; the cache is cleared when it grows past a few palettes.
struct Key {
    Argb c[7];
    bool high;
    bool operator==(const Key &o) const
    {
        return std::equal(std::begin(c), std::end(c), std::begin(o.c)) && high == o.high;
    }
};
size_t qHash(const Key &k, size_t seed = 0)
{
    return qHashRange(std::begin(k.c), std::end(k.c), seed ^ (k.high ? 0x9e3779b9u : 0u));
}

QMutex cacheLock;
QHash<Key, RainbowUi::NoticeTones> cache;

Argb toArgb(const QColor &c)
{
    // The inputs are opaque roles; a translucent theme colour is taken as drawn on black, as Kirigami draws nothing under it.
    return Argb(c.rgba()) | 0xFF000000u;
}
QColor toColor(Argb c)
{
    return QColor::fromRgba(c);
}
}

NoticeColors::NoticeColors(QObject *parent)
    : QObject(parent)
{
    // Breeze Light until the theme is bound, so an unbound object still draws readable notices.
    m_in.ground = 0xFFFFFFFFu;
    m_in.overlaySurface = 0xFFF7F7F7u;
    m_in.card = 0xFFEFF0F1u;
    m_in.onSurface = 0xFF232629u;
    m_in.onSurfaceMuted = 0xFF707D8Au;
    m_in.accent = 0xFF3DAEE9u;
    m_in.danger = 0xFFDA4453u;
    recompute();
}

#define INPUT(getter, setter, field)                                                                                                                           \
    QColor NoticeColors::getter() const                                                                                                                        \
    {                                                                                                                                                          \
        return toColor(m_in.field);                                                                                                                            \
    }                                                                                                                                                          \
    void NoticeColors::setter(const QColor &c)                                                                                                                 \
    {                                                                                                                                                          \
        setInput(m_in.field, c);                                                                                                                               \
    }

INPUT(ground, setGround, ground)
INPUT(overlaySurface, setOverlaySurface, overlaySurface)
INPUT(card, setCard, card)
INPUT(onSurface, setOnSurface, onSurface)
INPUT(onSurfaceMuted, setOnSurfaceMuted, onSurfaceMuted)
INPUT(accent, setAccent, accent)
INPUT(danger, setDanger, danger)
#undef INPUT

bool NoticeColors::highContrast() const
{
    return m_highContrast;
}

void NoticeColors::setHighContrast(bool on)
{
    if (on == m_highContrast) {
        return;
    }
    m_highContrast = on;
    Q_EMIT inputsChanged();
    recompute();
}

void NoticeColors::setInput(Argb &slot, const QColor &c)
{
    const Argb v = toArgb(c);
    if (v == slot) {
        return;
    }
    slot = v;
    Q_EMIT inputsChanged();
    recompute();
}

void NoticeColors::recompute()
{
    const Key key{{m_in.ground, m_in.overlaySurface, m_in.card, m_in.onSurface, m_in.onSurfaceMuted, m_in.accent, m_in.danger}, m_highContrast};
    {
        QMutexLocker lock(&cacheLock);
        auto it = cache.constFind(key);
        if (it != cache.constEnd()) {
            m_out = *it;
            Q_EMIT tonesChanged();
            return;
        }
    }
    const RainbowUi::NoticeTones tones = RainbowUi::Notice::derive(m_in, m_highContrast);
    {
        QMutexLocker lock(&cacheLock);
        if (cache.size() > 16) {
            cache.clear();
        }
        cache.insert(key, tones);
    }
    m_out = tones;
    Q_EMIT tonesChanged();
}

QColor NoticeColors::infoInk() const
{
    return toColor(m_out.infoInk);
}
QColor NoticeColors::infoPlate() const
{
    return toColor(m_out.infoPlate);
}
QColor NoticeColors::onInfo() const
{
    return toColor(m_out.onInfo);
}
QColor NoticeColors::cautionInk() const
{
    return toColor(m_out.cautionInk);
}
QColor NoticeColors::cautionPlate() const
{
    return toColor(m_out.cautionPlate);
}
QColor NoticeColors::onCaution() const
{
    return toColor(m_out.onCaution);
}
QColor NoticeColors::dangerInk() const
{
    return toColor(m_out.dangerInk);
}
QColor NoticeColors::dangerPlate() const
{
    return toColor(m_out.dangerPlate);
}
QColor NoticeColors::onDanger() const
{
    return toColor(m_out.onDanger);
}
QColor NoticeColors::dangerFill() const
{
    return toColor(m_out.dangerFill);
}
QColor NoticeColors::onDangerFill() const
{
    return toColor(m_out.onDangerFill);
}
QColor NoticeColors::muted() const
{
    return toColor(m_out.muted);
}
bool NoticeColors::infoNeutral() const
{
    return m_out.infoNeutral;
}
bool NoticeColors::separated() const
{
    return m_out.separated;
}

QColor NoticeColors::ink(const QString &tone) const
{
    if (tone == QLatin1String("caution")) {
        return cautionInk();
    }
    if (tone == QLatin1String("danger")) {
        return dangerInk();
    }
    return infoInk();
}

QColor NoticeColors::plate(const QString &tone) const
{
    if (tone == QLatin1String("caution")) {
        return cautionPlate();
    }
    if (tone == QLatin1String("danger")) {
        return dangerPlate();
    }
    return infoPlate();
}

QColor NoticeColors::onPlate(const QString &tone) const
{
    if (tone == QLatin1String("caution")) {
        return onCaution();
    }
    if (tone == QLatin1String("danger")) {
        return onDanger();
    }
    return onInfo();
}
