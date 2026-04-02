# Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
#
# This file is part of Jux Toolkit.
#
# Jux Toolkit is dual-licensed:
#   - AGPL-3.0 for open-source use (see LICENSE)
#   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
#
# Unless you have a commercial license, you must comply with the AGPL-3.0.

cmake_minimum_required(VERSION 3.20)
project(jux-launcher C)

set(CMAKE_C_STANDARD 17)

# Find JDK (for jni.h and jvm.lib)
find_package(JNI REQUIRED)

# Sources — main.c + Windows resource file
set(SOURCES main.c)
if(WIN32)
    list(APPEND SOURCES resource.rc)
endif()

add_executable(jux-launcher ${SOURCES})

target_include_directories(jux-launcher PRIVATE
    ${JNI_INCLUDE_DIRS}
)

target_link_libraries(jux-launcher PRIVATE
    ${JNI_LIBRARIES}
)

# Link pthread on Unix
if(UNIX)
    target_link_libraries(jux-launcher PRIVATE pthread)
endif()

# No dependency on jux.dll — the launcher only uses JNI.
# The Jux native library is loaded by the Java side (NativeLibraryLoader).
