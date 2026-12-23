package com.vexboost.app.apps;

interface IAppManager {
    String inspectPackage(String packageName);
    String uninstallSystemAppForUser(String packageName);
    String restoreSystemAppForUser(String packageName);
    String readBackgroundMode(String packageName);
    String setBackgroundMode(String packageName, String mode);
    String setBackgroundRestriction(String packageName, boolean restricted);
    String readAnimationScales();
    String writeAnimationScales(String values);
    void destroy();
}
