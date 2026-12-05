-keep class com.copt.optimize.lsp.** { *; }
-keepclassmembers class * implements io.github.libxposed.api.XposedModule { *; }
-keep class io.github.libxposed.** { *; }
-dontwarn io.github.libxposed.**

# 模块入口：只能靠 META-INF/xposed/java_init.list 的字符串引用，必须整类保留，
# 否则 R8 会把它们当“没人用”的类直接删掉，模块加载时就会 ClassNotFound（表现为所有开关都不生效）。
-keep class com.copt.optimize.lsp.CoptEntry { *; }
-keep class com.mi.onextbox.lsp.OosLspModuleEntry { *; }
-keep class dev.puitheme.StatusBarModule { *; }
-keep class dev.puitheme.C17Module { *; }
-keep class com.luckyzyx.luckytool.hook.MainHook { *; }
-keep class com.highcapable.yukihookapi.** { *; }
-dontwarn com.highcapable.yukihookapi.**