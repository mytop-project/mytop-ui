# SPDX-FileCopyrightText: 2026 Onii Mediaworks
# SPDX-License-Identifier: GPL-3.0-only
find_package(Qt6 ${QT_MIN_VERSION} REQUIRED COMPONENTS Test QuickTest)

qt_add_executable(tst_noticemath tst_noticemath.cpp)
target_link_libraries(tst_noticemath PRIVATE rainbowui Qt6::Test)
target_compile_definitions(tst_noticemath PRIVATE NOTICE_INPUTS="${CMAKE_CURRENT_SOURCE_DIR}/notice-inputs.txt")
add_test(NAME noticemath COMMAND tst_noticemath)

# QML tests through the module as an app imports it: from <build>/qml, offscreen, with Kirigami installed.
qt_add_executable(tst_components tst_components.cpp)
target_link_libraries(tst_components PRIVATE Qt6::QuickTest Qt6::Quick Qt6::Qml)
target_compile_definitions(tst_components PRIVATE QUICK_TEST_SOURCE_DIR="${CMAKE_CURRENT_SOURCE_DIR}")
add_dependencies(tst_components rainbowuiplugin)
add_test(NAME components COMMAND tst_components -import "${QT_QML_OUTPUT_DIRECTORY}" -input "${CMAKE_CURRENT_SOURCE_DIR}/tst_components.qml")
set_tests_properties(components PROPERTIES ENVIRONMENT "QT_QPA_PLATFORM=offscreen;QT_QUICK_CONTROLS_STYLE=org.kde.desktop")
