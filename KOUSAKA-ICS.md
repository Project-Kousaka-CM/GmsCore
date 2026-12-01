# Project Kousaka ICS support

The `kousaka-ics` branch is based on upstream GmsCore `v0.3.18.252432`
(`f686900c68aa84d1605b52304f6615f3593c6f50`). Kousaka compatibility work is
kept as individual commits after that upstream revision so fixes can be
reviewed and cherry-picked independently.

This branch targets Android 4.0.4 / API 15. It lowers the install floor to API
14 where needed and adapts account UI, GServices, ABI selection, OkHttp startup,
MCS connectivity reporting, and unsupported API-21 maintenance. Newer optional
Wallet, Folsom, and location-history paths remain outside the ICS support
target. Device-specific CM9 location integration remains in the d2vzw device
tree.

The login browser step follows the flow used by Google Login Service 4.4.4:
load `https://accounts.google.com/o/android/auth`, collect its `oauth_token`
cookie after page completion, and exchange that token through microG's normal
auth request. This was tested on a Verizon SCH-I535 running Kousaka CM9: the
interactive sign-in and 2FA flow completed, the account appeared in Android's
account list, and microG account-management pages opened already authenticated.
Other account pages still have old-WebView rendering and interaction defects.

## Build

Build GmsCore with the device-tree script and JDK 17 / Android SDK 35:

```sh
ANDROID_SDK_ROOT=/path/to/android-sdk \
JAVA_HOME=/path/to/jdk-17 \
  device/samsung/d2vzw/scripts/build-microg-gmscore.sh 0.3.18
```

The ROM signs the resulting APK with its platform key. Do not commit local SDK
paths or generated build outputs to this repository.
