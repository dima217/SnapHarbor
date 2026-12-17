cmake_minimum_required(VERSION 3.22.1)

project(SnapHarborNative LANGUAGES C CXX)

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

set(ENABLE_EXAMPLES OFF CACHE BOOL "" FORCE)
set(ENABLE_UTILS OFF CACHE BOOL "" FORCE)
set(ENABLE_LIBKRB5 OFF CACHE BOOL "" FORCE)
set(ENABLE_GSSAPI OFF CACHE BOOL "" FORCE)
set(ENABLE_OPENSSL OFF CACHE BOOL "" FORCE)

add_subdirectory(
        third_party/libsmb2
)

add_library(
        snapharbor_native
        SHARED
        native-lib.cpp
)

target_link_libraries(
        snapharbor_native
        PRIVATE
        smb2
)

set(NATIVE_OUTPUT_DIR
        "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}"
)

file(MAKE_DIRECTORY "${NATIVE_OUTPUT_DIR}")

add_custom_command(
        TARGET snapharbor_native
        POST_BUILD
        COMMAND
        ${CMAKE_COMMAND} -E copy_if_different
        "$<TARGET_FILE:snapharbor_native>"
        "${NATIVE_OUTPUT_DIR}/$<TARGET_FILE_NAME:snapharbor_native>"
        COMMENT "Copying SnapHarbor native library to jniLibs"
)
