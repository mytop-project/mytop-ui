// SPDX-FileCopyrightText: 2026 Onii Mediaworks
// SPDX-License-Identifier: GPL-3.0-only
#pragma once

#include <QColor>
#include <QObject>
#include <QtQml/qqmlregistration.h>

#include "noticemath.h"
#include "rainbowui_export.h"

/// The notice colours for QML: bind the theme's roles in, read the three tones out. Derived by the same algorithm as
/// mytop-ui's notices/ (NoticeColors.derive), cached per palette, so binding it to Kirigami.Theme costs one derivation
/// per theme, not per notice.
///
/// Inputs (all opaque): ground (the page background), overlaySurface and card (other surfaces a notice may sit on),
/// onSurface and onSurfaceMuted (text), accent and danger. highContrast raises the text floor from 4.5:1 to 7:1.
class RAINBOWUI_EXPORT NoticeColors : public QObject
{
    Q_OBJECT
    QML_ELEMENT

    Q_PROPERTY(QColor ground READ ground WRITE setGround NOTIFY inputsChanged)
    Q_PROPERTY(QColor overlaySurface READ overlaySurface WRITE setOverlaySurface NOTIFY inputsChanged)
    Q_PROPERTY(QColor card READ card WRITE setCard NOTIFY inputsChanged)
    Q_PROPERTY(QColor onSurface READ onSurface WRITE setOnSurface NOTIFY inputsChanged)
    Q_PROPERTY(QColor onSurfaceMuted READ onSurfaceMuted WRITE setOnSurfaceMuted NOTIFY inputsChanged)
    Q_PROPERTY(QColor accent READ accent WRITE setAccent NOTIFY inputsChanged)
    Q_PROPERTY(QColor danger READ danger WRITE setDanger NOTIFY inputsChanged)
    Q_PROPERTY(bool highContrast READ highContrast WRITE setHighContrast NOTIFY inputsChanged)

    Q_PROPERTY(QColor infoInk READ infoInk NOTIFY tonesChanged)
    Q_PROPERTY(QColor infoPlate READ infoPlate NOTIFY tonesChanged)
    Q_PROPERTY(QColor onInfo READ onInfo NOTIFY tonesChanged)
    Q_PROPERTY(QColor cautionInk READ cautionInk NOTIFY tonesChanged)
    Q_PROPERTY(QColor cautionPlate READ cautionPlate NOTIFY tonesChanged)
    Q_PROPERTY(QColor onCaution READ onCaution NOTIFY tonesChanged)
    Q_PROPERTY(QColor dangerInk READ dangerInk NOTIFY tonesChanged)
    Q_PROPERTY(QColor dangerPlate READ dangerPlate NOTIFY tonesChanged)
    Q_PROPERTY(QColor onDanger READ onDanger NOTIFY tonesChanged)
    Q_PROPERTY(QColor dangerFill READ dangerFill NOTIFY tonesChanged)
    Q_PROPERTY(QColor onDangerFill READ onDangerFill NOTIFY tonesChanged)
    Q_PROPERTY(QColor muted READ muted NOTIFY tonesChanged)
    Q_PROPERTY(bool infoNeutral READ infoNeutral NOTIFY tonesChanged)
    Q_PROPERTY(bool separated READ separated NOTIFY tonesChanged)

public:
    explicit NoticeColors(QObject *parent = nullptr);

    QColor ground() const;
    void setGround(const QColor &c);
    QColor overlaySurface() const;
    void setOverlaySurface(const QColor &c);
    QColor card() const;
    void setCard(const QColor &c);
    QColor onSurface() const;
    void setOnSurface(const QColor &c);
    QColor onSurfaceMuted() const;
    void setOnSurfaceMuted(const QColor &c);
    QColor accent() const;
    void setAccent(const QColor &c);
    QColor danger() const;
    void setDanger(const QColor &c);
    bool highContrast() const;
    void setHighContrast(bool on);

    QColor infoInk() const;
    QColor infoPlate() const;
    QColor onInfo() const;
    QColor cautionInk() const;
    QColor cautionPlate() const;
    QColor onCaution() const;
    QColor dangerInk() const;
    QColor dangerPlate() const;
    QColor onDanger() const;
    QColor dangerFill() const;
    QColor onDangerFill() const;
    QColor muted() const;
    bool infoNeutral() const;
    bool separated() const;

    /// The ink, plate and text colours of one tone by name ("info", "caution" or "danger"); "info" for anything else.
    Q_INVOKABLE QColor ink(const QString &tone) const;
    Q_INVOKABLE QColor plate(const QString &tone) const;
    Q_INVOKABLE QColor onPlate(const QString &tone) const;

Q_SIGNALS:
    void inputsChanged();
    void tonesChanged();

private:
    void setInput(RainbowUi::Argb &slot, const QColor &c);
    void recompute();

    RainbowUi::NoticeInputs m_in;
    bool m_highContrast = false;
    RainbowUi::NoticeTones m_out;
};
