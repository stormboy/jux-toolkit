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

# Prefer the JDK passed via -DJAVA_HOME (the Gradle build does this) or
# $JAVA_HOME; FindJNI otherwise guesses and may pick an older JDK.
if(NOT DEFINED JAVA_HOME AND DEFINED ENV{JAVA_HOME})
    set(JAVA_HOME "$ENV{JAVA_HOME}")
endif()

# Find JDK (for jni.h and jvm.lib / libjvm.so). Only the JVM component is
# needed — requiring AWT fails on headless JDK installs.
find_package(JNI REQUIRED COMPONENTS JVM)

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

# libjvm.so is not on the default loader path on Linux — embed its
# directory as an rpath so the launcher runs without LD_LIBRARY_PATH.
if(UNIX AND NOT APPLE)
    get_filename_component(JUX_JVM_LIB_DIR "${JAVA_JVM_LIBRARY}" DIRECTORY)
    set_target_properties(jux-launcher PROPERTIES
        BUILD_RPATH "${JUX_JVM_LIB_DIR}"
        INSTALL_RPATH "${JUX_JVM_LIB_DIR}")
endif()

# No dependency on jux.dll — the launcher only uses JNI.
# The Jux native library is loaded by the Java side (NativeLibraryLoader).
