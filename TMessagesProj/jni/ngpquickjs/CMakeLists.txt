cmake_minimum_required(VERSION 3.22)
project(ngpquickjs C)

set(QJS "${CMAKE_CURRENT_SOURCE_DIR}/../twidget/widget-sandbox/packages/ios/Sources/CQuickJS")
if(NOT EXISTS "${QJS}/quickjs/quickjs.c")
    message(FATAL_ERROR "QuickJS sources not found at ${QJS}/quickjs")
endif()

add_library(ngpquickjs SHARED
    "${QJS}/quickjs/quickjs.c"
    "${QJS}/quickjs/dtoa.c"
    "${QJS}/quickjs/libregexp.c"
    "${QJS}/quickjs/libunicode.c"
    "${QJS}/shim/qjs_shim.c"
    quickjs_jni.c)

target_include_directories(ngpquickjs PRIVATE "${QJS}/include" "${QJS}/quickjs")
target_compile_definitions(ngpquickjs PRIVATE _GNU_SOURCE QUICKJS_NG_BUILD)
target_compile_options(ngpquickjs PRIVATE -O2 -fvisibility=hidden -fno-strict-aliasing -Wno-unused-parameter)
target_link_options(ngpquickjs PRIVATE -Wl,--gc-sections -Wl,-z,max-page-size=16384)
target_link_libraries(ngpquickjs PRIVATE log m)
