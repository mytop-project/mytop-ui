# SPDX-FileCopyrightText: 2026 Onii Mediaworks
# SPDX-License-Identifier: GPL-3.0-only
#
# mytop-ui's Qt side (mytop-project/tracker#1034): the QML module com.oniimediaworks.rainbow.ui, built on stock
# Kirigami, and its C++ library librainbowui. The same version as the rest of mytop-ui (lib.version in
# ../gradle.properties). Built and tested in CI only (.github/workflows/qt.yml).
cmake_minimum_required(VERSION 3.22)

file(STRINGS "${CMAKE_CURRENT_SOURCE_DIR}/../gradle.properties" _libversion REGEX "^lib\\.version=")
string(REGEX REPLACE "^lib\\.version=" "" RAINBOW_UI_VERSION "${_libversion}")
project(rainbow-ui VERSION ${RAINBOW_UI_VERSION} LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_AUTOMOC ON)
set(QT_MIN_VERSION 6.6)

include(GNUInstallDirs)
include(GenerateExportHeader)
include(CTest)

find_package(Qt6 ${QT_MIN_VERSION} REQUIRED COMPONENTS Core Gui Qml Quick QuickControls2)
qt_standard_project_setup(REQUIRES 6.6)

# Where the QML module installs. Qt's own QML directory by default (lib64/qt6/qml on Fedora).
set(RAINBOW_UI_QML_INSTALL_DIR "${QT6_INSTALL_QML}" CACHE PATH "Where the QML module is installed, relative to the prefix")

# The QML module lands under <build>/qml/com/oniimediaworks/rainbow/ui, so tests and the gallery import it from there.
set(QT_QML_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}/qml")

qt_add_library(rainbowui SHARED)
set_target_properties(rainbowui PROPERTIES
    VERSION ${PROJECT_VERSION}
    SOVERSION ${PROJECT_VERSION_MAJOR}.${PROJECT_VERSION_MINOR}
    OUTPUT_NAME rainbowui)
generate_export_header(rainbowui BASE_NAME rainbowui)
target_include_directories(rainbowui PUBLIC
    $<BUILD_INTERFACE:${CMAKE_CURRENT_SOURCE_DIR}/src>
    $<BUILD_INTERFACE:${CMAKE_CURRENT_BINARY_DIR}>
    $<INSTALL_INTERFACE:${CMAKE_INSTALL_INCLUDEDIR}/rainbowui>)

set_source_files_properties(qml/Tokens.qml PROPERTIES QT_QML_SINGLETON_TYPE TRUE)

qt_add_qml_module(rainbowui
    URI com.oniimediaworks.rainbow.ui
    VERSION 1.0
    PLUGIN_TARGET rainbowuiplugin
    SOURCES
        src/noticemath.h src/noticemath.cpp
        src/noticecolors.h src/noticecolors.cpp
    QML_FILES
        qml/Tokens.qml
        qml/Notice.qml
        qml/StatusLabel.qml
        qml/CheckBox.qml
        qml/ComboBox.qml
    DEPENDENCIES
        QtQuick
        QtQuick.Controls
        QtQuick.Layouts
)
target_link_libraries(rainbowui PUBLIC Qt6::Core Qt6::Gui Qt6::Qml Qt6::Quick Qt6::QuickControls2)

install(TARGETS rainbowui EXPORT RainbowUiTargets
    LIBRARY DESTINATION ${CMAKE_INSTALL_LIBDIR}
    ARCHIVE DESTINATION ${CMAKE_INSTALL_LIBDIR})
install(FILES src/noticemath.h src/noticecolors.h ${CMAKE_CURRENT_BINARY_DIR}/rainbowui_export.h
    DESTINATION ${CMAKE_INSTALL_INCLUDEDIR}/rainbowui)
install(TARGETS rainbowuiplugin
    LIBRARY DESTINATION ${RAINBOW_UI_QML_INSTALL_DIR}/com/oniimediaworks/rainbow/ui)
install(FILES
        ${QT_QML_OUTPUT_DIRECTORY}/com/oniimediaworks/rainbow/ui/qmldir
        ${QT_QML_OUTPUT_DIRECTORY}/com/oniimediaworks/rainbow/ui/rainbowui.qmltypes
    DESTINATION ${RAINBOW_UI_QML_INSTALL_DIR}/com/oniimediaworks/rainbow/ui)
install(EXPORT RainbowUiTargets NAMESPACE RainbowUi:: DESTINATION ${CMAKE_INSTALL_LIBDIR}/cmake/RainbowUi)

option(RAINBOW_UI_BUILD_GALLERY "Build the gallery (CI screenshots); not installed" ON)
if(RAINBOW_UI_BUILD_GALLERY)
    add_subdirectory(gallery)
endif()
if(BUILD_TESTING)
    add_subdirectory(tests)
endif()
