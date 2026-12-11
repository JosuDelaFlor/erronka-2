cmake_minimum_required(VERSION 3.22.1)
project(bank_integrity C)

add_library(frida-check
    SHARED

    src/main/jni/frida-check.c)

target_link_options(frida-check PRIVATE "-Wl,-z,max-page-size=16384")
