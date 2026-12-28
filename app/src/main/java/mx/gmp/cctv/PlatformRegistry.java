package mx.gmp.cctv;

import android.content.pm.PackageManager;

/**
 * Installation discovery only. A package being installed does not authorize
 * access to the other application's private data, session or streams.
 */
final class PlatformRegistry {
    enum Platform {
        DMSS("DMSS / Dahua", "com.mm.android.DMSS", 0, "DoLynk Developer"),
        TAPO("TP-Link Tapo", "com.tplink.iot", 1, "Tapo Open API / SDK"),
        UNIARCH("Uniarch / ArchLive", "com.app.archlivestream.service", 2, "Uniview EZCloud App SDK"),
        YOOSEE("Yoosee", "com.yoosee", 3, "Gwell CloudLink P2P");
        final String label, packageName, sdk;
        final int brandIndex;
        Platform(String label,String packageName,int brandIndex,String sdk) {
            this.label=label;
            this.packageName=packageName;
            this.brandIndex=brandIndex;
            this.sdk=sdk;
        }
    }
    private PlatformRegistry() {}
    static boolean installed(PackageManager pm,Platform platform) {
        try {
            pm.getPackageInfo(platform.packageName,0);
            return true;
        } catch(PackageManager.NameNotFoundException|SecurityException e) {
            return false;
        }
    }
}
