package com.copt.optimize

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import com.copt.optimize.ui.CoptExtraPage
import com.copt.optimize.ui.CoptInlineAppend
import com.mi.onextbox.ui.screens.CoptExtraPageHost

/**
 * 启动即执行：把整合层的内容注入 O 的功能页（追加到详情页底部）。
 * 用 ContentProvider 是为了保证在任何一个 Activity 之前完成注入。
 */
class CoptInitializer : ContentProvider() {

    override fun onCreate(): Boolean {
        CoptExtraPageHost.content = { category -> CoptExtraPage(category) }
        CoptExtraPageHost.inline = { mode -> CoptInlineAppend(mode) }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}