// SPDX-License-Identifier: GPL-3.0-only
package com.mi.onextbox

/**
 * 合并包之后的真实 applicationId（唯一真源，取自 Gradle 的 Application BuildConfig）。
 *
 * 上游代码里散落着 "com.mi.onextbox" 字面量：在独立安装的 O 上它等于自身包名，
 * 但合并进 C优化 之后该包并不存在，会让
 * [android.content.Context.createPackageContext]、Provider authority、
 * 广播 action、Resources.getIdentifier 全部失配，表现为"功能没效果"。
 * 这里统一改成运行时真实包名，逻辑与上游完全一致。
 */
object ModuleIdentity {
    @JvmField
    val PACKAGE: String = BuildConfig.APPLICATION_ID
}