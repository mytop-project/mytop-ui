# SPDX-FileCopyrightText: 2026 Onii Mediaworks
# SPDX-License-Identifier: GPL-3.0-only
# The QML gallery: every component of the Qt side on one page. CI runs it offscreen and keeps the screenshot.
qt_add_executable(rainbowui-gallery main.cpp)
qt_add_qml_module(rainbowui-gallery
    URI com.oniimediaworks.rainbow.ui.gallery
    VERSION 1.0
    OUTPUT_DIRECTORY ${CMAKE_CURRENT_BINARY_DIR}/qml/com/oniimediaworks/rainbow/ui/gallery
    QML_FILES Gallery.qml)
target_link_libraries(rainbowui-gallery PRIVATE Qt6::Quick Qt6::Qml Qt6::QuickControls2)
add_dependencies(rainbowui-gallery rainbowuiplugin)
target_compile_definitions(rainbowui-gallery PRIVATE RAINBOWUI_BUILD_QML_DIR="${QT_QML_OUTPUT_DIRECTORY}")
