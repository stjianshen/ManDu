package com.linxi.mandu.data.archive

import java.io.IOException

/** 打开压缩包/阅读条目时需要密码（或密码错误）。 */
class PasswordRequiredException(message: String = "需要密码") : IOException(message)

/** 提供了密码但校验失败。 */
class WrongPasswordException(message: String = "密码错误") : IOException(message)

/** 压缩包损坏 / 格式不受支持 / 条目损坏。 */
class ArchiveCorruptException(message: String = "压缩包损坏或不受支持", cause: Throwable? = null) :
    IOException(message, cause)
