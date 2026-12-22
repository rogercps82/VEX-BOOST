package com.vexboost.app.apps;

interface IAppManager {
    String inspectPackage(String packageName);
    String uninstallSystemAppForUser(String packageName);
    String restoreSystemAppForUser(String packageName);
    void destroy() = 16777114;
}