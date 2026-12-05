-keep class com.copt.optimize.lsp.** { *; }
-keepclassmembers class * implements io.github.libxposed.api.XposedModule { *; }
-keep class io.github.libxposed.** { *; }
-dontwarn io.github.libxposed.**

# 模块入口：只能靠 META-INF/xposed/java_init.list 的字符串引用，必须整类保留，
# 否则 R8 会把它们当“没人用”的类直接删掉，模块加载时就会 ClassNotFound（表现为所有开关都不生效）。
# LuckyTool 的入口是 YukiHook 的 KSP 编译期自动生成的 com.luckyzyx.luckytool.hook.Entry
# （继承 LibXposed102Entry，负责创建 MainHook），不是 MainHook 本身 —— MainHook 只是 YukiHook 的
# 模块逻辑类，不实现 libxposed 的 XposedModule，直接写进清单会让整个模块加载失败。
-keep class com.copt.optimize.lsp.CoptEntry { *; }
-keep class com.mi.onextbox.lsp.OosLspModuleEntry { *; }
-keep class dev.puitheme.StatusBarModule { *; }
-keep class dev.puitheme.C17Module { *; }
-keep class com.luckyzyx.luckytool.hook.Entry { *; }
-keep class com.luckyzyx.luckytool.hook.MainHook { *; }
-keep class com.highcapable.yukihookapi.** { *; }
-dontwarn com.highcapable.yukihookapi.**