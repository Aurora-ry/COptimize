package com.copt.optimize

import androidx.core.content.FileProvider

/** 供 ONextBox 侧使用的 FileProvider 节点，避免与 LuckyTool 的 Provider 节点同名合并冲突。 */
class CompatFileProvider : FileProvider()