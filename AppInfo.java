package dedeadend.killmyapps.model;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.List;

public class AppInfo {
    final private String name, nameLower, pkgName;
    final private PackageManager pm;
    final private ApplicationInfo applicationInfo;
    final private ResolveInfo resolveInfo;
    private volatile Drawable icon; // loaded lazily, only when a row is actually shown

    AppInfo(Context context, ApplicationInfo applicationInfo) {
        pm = context.getPackageManager();
        this.applicationInfo = applicationInfo;
        this.resolveInfo = null;
        name = applicationInfo.loadLabel(pm).toString();
        nameLower = name.toLowerCase();
        pkgName = applicationInfo.packageName;
    }

    AppInfo(Context context, ResolveInfo resolveInfo) {
        pm = context.getPackageManager();
        this.applicationInfo = null;
        this.resolveInfo = resolveInfo;
        name = resolveInfo.loadLabel(pm).toString();
        nameLower = name.toLowerCase();
        pkgName = resolveInfo.activityInfo.packageName;
    }

    public String getName() {
        return name;
    }

    public String getPkgName() {
        return pkgName;
    }

    public Drawable getIcon() {
        Drawable result = icon;
        if (result == null) {
            result = applicationInfo != null ? applicationInfo.loadIcon(pm) : resolveInfo.loadIcon(pm);
            icon = result;
        }
        return result;
    }

    public int compareTo(AppInfo b) {
        return nameLower.compareTo(b.nameLower);
    }

    public static class utils {
        public static List<AppInfo> applicationInfoList2AppInfoList(Context context, List<ApplicationInfo> applicationsInfo) {
            List<AppInfo> appsList = new ArrayList<>(applicationsInfo.size());
            for (ApplicationInfo applicationInfo : applicationsInfo) {
                appsList.add(new AppInfo(context, applicationInfo));
            }
            return appsList;
        }

        public static List<AppInfo> resolveInfoList2AppInfoList(Context context, List<ResolveInfo> resolvesInfo) {
            List<AppInfo> appsList = new ArrayList<>(resolvesInfo.size());
            for (ResolveInfo resolveInfo : resolvesInfo) {
                appsList.add(new AppInfo(context, resolveInfo));
            }
            return appsList;
        }
    }
}
