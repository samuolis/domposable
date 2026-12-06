package io.github.samuolis.domposable.editor

import kotlinx.browser.document
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.compose.web.dom.Img
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLImageElement
import org.w3c.files.Blob
import org.w3c.files.FileReader
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.js.unsafeCast

/** Open a browser-local URL. The browser's oriented image supplies both the viewport and Canvas export. */
suspend fun loadDomposableEditorImage(url: String): DomposableEditorImage {
    val image = loadBrowserImage(url)
    require(image.naturalWidth > 0 && image.naturalHeight > 0)
    return DomposableEditorImage(image.naturalWidth, image.naturalHeight, paint = { frame, description ->
        val m = frame.matrix()
        val aspect = frame.region.width / frame.region.height
        val translate = "translate(${m.offsetX * FULL_QUALITY}%, ${m.offsetY * FULL_QUALITY}%)"
        val matrix = "matrix(${m.scaleX}, ${m.shearY / aspect}, ${m.shearX * aspect}, ${m.scaleY}, 0, 0)"
        Img(src = url, alt = description, attrs = {
            attr("draggable", "false")
            style {
                property("position", "absolute")
                property("inset", "0")
                property("width", "100%")
                property("height", "100%")
                property("max-width", "none")
                property("object-fit", "fill")
                property("pointer-events", "none")
                property("transform-origin", "0 0")
                property("transform", "$translate $matrix")
            }
        })
    }, encode = { frame, format, maxEdge, quality ->
        val (w, h) = frame.outputSize(image.naturalWidth, image.naturalHeight, maxEdge)
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        canvas.width = w
        canvas.height = h
        val ctx = checkNotNull(canvas.getContext("2d")).asDynamic()
        val m = frame.matrix()
        ctx.setTransform(m.scaleX * w, m.shearY * h, m.shearX * w, m.scaleY * h, m.offsetX * w, m.offsetY * h)
        ctx.drawImage(image, 0, 0, 1, 1)
        val blob =
            suspendCancellableCoroutine<Blob> { cont ->
                canvas.asDynamic().toBlob({ result: Blob? ->
                    if (cont.isActive) {
                        if (result != null) {
                            cont.resume(result)
                        } else {
                            cont.resumeWithException(IllegalStateException("Could not encode crop"))
                        }
                    }
                }, format.mimeType, quality.toDouble() / FULL_QUALITY)
            }
        val bytes =
            suspendCancellableCoroutine<ByteArray> { cont ->
                val reader = FileReader()
                reader.onload = { cont.resume(Int8Array(reader.result as ArrayBuffer).unsafeCast<ByteArray>()) }
                reader.onerror = { cont.resumeWithException(IllegalStateException("Could not read encoded crop")) }
                cont.invokeOnCancellation { reader.abort() }
                reader.readAsArrayBuffer(blob)
            }
        EditedImage(bytes, blob.type, w, h)
    })
}

private suspend fun loadBrowserImage(url: String): HTMLImageElement =
    suspendCancellableCoroutine<HTMLImageElement> { cont ->
        val img = document.createElement("img") as HTMLImageElement

        fun detach() {
            img.onload = null
            img.onerror = null
        }
        img.onload = {
            detach()
            cont.resume(img)
        }
        img.onerror = { _, _, _, _, _ ->
            detach()
            cont.resumeWithException(IllegalArgumentException("Invalid image"))
        }
        cont.invokeOnCancellation { detach() }
        img.src = url
    }
