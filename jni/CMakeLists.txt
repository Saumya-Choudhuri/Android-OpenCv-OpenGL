cmake_minimum_required(VERSION 3.22.1)
project(edge_processor LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

add_library(edge_processor SHARED
    src/native-lib.cpp
)

target_include_directories(edge_processor
    PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/include
)

find_package(OpenCV REQUIRED core imgproc)

if(NOT OpenCV_FOUND)
    message(FATAL_ERROR "OpenCV not found. Set OpenCV_DIR to the OpenCV Android SDK native directory.")
endif()

target_include_directories(edge_processor
    PRIVATE
        ${OpenCV_INCLUDE_DIRS}
)

target_link_libraries(edge_processor
    PRIVATE
        ${OpenCV_LIBS}
        android
        log
)
