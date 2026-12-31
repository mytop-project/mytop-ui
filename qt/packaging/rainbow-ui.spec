# SPDX-FileCopyrightText: 2026 Onii Mediaworks
# SPDX-License-Identifier: GPL-3.0-only
#
# mytop-ui's Qt side as an RPM (mytop-project/tracker#1034). Built from a `git archive` of LICENSE, gradle.properties and
# qt/ named mytop-ui-<version>.tar.gz; the version is lib.version in gradle.properties. Apps require a range, for example
# (rainbow-ui >= 0.7.2 with rainbow-ui < 0.8), and the library is linked dynamically.
Name:           rainbow-ui
Version:        0.7.2
Release:        %{?build_release}%{!?build_release:1}%{?dist}
Summary:        Onii Rainbow's shared Qt Quick components on Kirigami
License:        GPL-3.0-only
URL:            https://github.com/mytop-project/mytop-ui
Source0:        mytop-ui-%{version}.tar.gz

BuildRequires:  cmake
BuildRequires:  gcc-c++
BuildRequires:  qt6-rpm-macros
BuildRequires:  pkgconfig(Qt6Core) >= 6.6
BuildRequires:  pkgconfig(Qt6Gui)
BuildRequires:  pkgconfig(Qt6Qml)
BuildRequires:  pkgconfig(Qt6Quick)
BuildRequires:  pkgconfig(Qt6QuickControls2)
Requires:       kf6-kirigami%{?_isa}
Requires:       qt6-qtdeclarative%{?_isa}

%description
The QML module com.oniimediaworks.rainbow.ui and its library: the shared measures, the notice colours, notices,
status labels and form controls the Lavender and Lilac apps use, from the same sources as OniiDroid's and Pythia's
Compose components.

%package devel
Summary:        Headers and CMake files for %{name}
Requires:       %{name}%{?_isa} = %{version}-%{release}

%description devel
Headers and CMake package files for building against librainbowui.

%prep
%autosetup -n mytop-ui-%{version}

%build
%cmake -S qt -DBUILD_TESTING=OFF -DRAINBOW_UI_BUILD_GALLERY=OFF -DRAINBOW_UI_QML_INSTALL_DIR=%{_qt6_qmldir}
%cmake_build

%install
%cmake_install

%files
%license LICENSE
%{_libdir}/librainbowui.so.0.*
%dir %{_qt6_qmldir}/com/oniimediaworks
%dir %{_qt6_qmldir}/com/oniimediaworks/rainbow
%{_qt6_qmldir}/com/oniimediaworks/rainbow/ui/

%files devel
%{_includedir}/rainbowui/
%{_libdir}/librainbowui.so
%{_libdir}/cmake/RainbowUi/
