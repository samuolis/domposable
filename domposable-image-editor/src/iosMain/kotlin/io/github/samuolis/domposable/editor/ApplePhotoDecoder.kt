@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.samuolis.domposable.editor

import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.request.ImageRequest
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFNumberCreate
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFNumberIntType
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGColorSpaceCreateWithName
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageGetHeight
import platform.CoreGraphics.CGImageGetWidth
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.kCGBitmapByteOrder32Big
import platform.CoreGraphics.kCGColorSpaceSRGB
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSURL
import platform.ImageIO.CGImageSourceCreateThumbnailAtIndex
import platform.ImageIO.CGImageSourceCreateWithURL
import platform.ImageIO.kCGImageSourceCreateThumbnailFromImageAlways
import platform.ImageIO.kCGImageSourceCreateThumbnailWithTransform
import platform.ImageIO.kCGImageSourceThumbnailMaxPixelSize

private const val BITS_PER_CHANNEL = 8uL
private const val BYTES_PER_PIXEL = 4
private const val MAX_DECODE_EDGE = 4096

/** Image I/O applies camera orientation and supports HEIC while decoding a bounded thumbnail. */
internal actual fun ImageRequest.Builder.configureEditorDecode(edge: Int) {
    decoderFactory { result, _, _ ->
        Decoder {
            withContext(Dispatchers.Default) {
                decodeApplePhoto(result.source.file().toString(), edge.coerceAtMost(MAX_DECODE_EDGE))
            }
        }
    }
}

private fun decodeApplePhoto(
    path: String,
    edge: Int,
): DecodeResult? =
    memScoped {
        val url = checkNotNull(CFBridgingRetain(NSURL.fileURLWithPath(path)))
        val source =
            try {
                CGImageSourceCreateWithURL(url.reinterpret(), null)
            } finally {
                CFRelease(url)
            }
                ?: return@memScoped null
        try {
            val maxSize = alloc<IntVar>().apply { value = edge }
            val number = checkNotNull(CFNumberCreate(null, kCFNumberIntType, maxSize.ptr))
            val options = checkNotNull(CFDictionaryCreateMutable(null, 0, null, null))
            val image =
                try {
                    CFDictionarySetValue(options, kCGImageSourceCreateThumbnailFromImageAlways, kCFBooleanTrue)
                    CFDictionarySetValue(options, kCGImageSourceCreateThumbnailWithTransform, kCFBooleanTrue)
                    CFDictionarySetValue(options, kCGImageSourceThumbnailMaxPixelSize, number)
                    CGImageSourceCreateThumbnailAtIndex(source, 0u, options)
                } finally {
                    CFRelease(options)
                    CFRelease(number)
                } ?: return@memScoped null
            try {
                val bitmap = image.toEditorBitmap()
                DecodeResult(bitmap.asImage(), isSampled = maxOf(bitmap.width, bitmap.height) >= edge)
            } finally {
                CGImageRelease(image)
            }
        } finally {
            CFRelease(source)
        }
    }

private fun CGImageRef.toEditorBitmap(): Bitmap {
    val width = CGImageGetWidth(this)
    val height = CGImageGetHeight(this)
    val rowBytes = width * BYTES_PER_PIXEL.toUInt()
    val rgba = ByteArray((rowBytes * height).toInt())
    val space = checkNotNull(CGColorSpaceCreateWithName(kCGColorSpaceSRGB))
    try {
        rgba.usePinned { pixels ->
            val context =
                checkNotNull(
                    CGBitmapContextCreate(
                        pixels.addressOf(0),
                        width,
                        height,
                        BITS_PER_CHANNEL,
                        rowBytes,
                        space,
                        CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value or kCGBitmapByteOrder32Big,
                    ),
                )
            try {
                CGContextDrawImage(context, CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()), this)
            } finally {
                CGContextRelease(context)
            }
        }
    } finally {
        CGColorSpaceRelease(space)
    }
    return Bitmap().apply {
        val info = ImageInfo(width.toInt(), height.toInt(), ColorType.RGBA_8888, ColorAlphaType.PREMUL)
        check(installPixels(info, rgba, rowBytes.toInt()))
        setImmutable()
    }
}
