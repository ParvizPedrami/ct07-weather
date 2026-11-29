# «Погода CT07» в прошивке LineageOS 14.1: /system/priv-app/CT07Weather.
# Положить сюда CT07Weather.apk (релиз с GitHub, подписан ключом погоды) и добавить в device.mk:
#   PRODUCT_PACKAGES += CT07Weather
# PRESIGNED — подпись сохраняется, поэтому обновления с GitHub ставятся поверх системной версии.
LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := CT07Weather
LOCAL_MODULE_CLASS := APPS
LOCAL_MODULE_TAGS := optional
LOCAL_MODULE_SUFFIX := $(COMMON_ANDROID_PACKAGE_SUFFIX)
LOCAL_SRC_FILES := CT07Weather.apk
LOCAL_CERTIFICATE := PRESIGNED
LOCAL_PRIVILEGED_MODULE := true
LOCAL_DEX_PREOPT := false
include $(BUILD_PREBUILT)
