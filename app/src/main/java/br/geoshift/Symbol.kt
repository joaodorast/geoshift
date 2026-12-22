package br.geoshift

import android.graphics.*
import android.graphics.drawable.Drawable
import androidx.core.graphics.PathParser

enum class Symbol(val data:String) {
    SEARCH("M17 10a7 7 0 1 1-14 0a7 7 0 1 1 14 0M15 15L21 21"),
    SETTINGS("M3 7H7M12 7H21M3 17H13M18 17H21M12 7a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0M18 17a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0"),
    HEART("M12 21L4 13C-3 5 7 0 12 7C17 0 27 5 20 13Z"),
    SHIELD("M12 2L21 6V11Q21 18 12 22Q3 18 3 11V6ZM8 12L11 15L16 9"),
    ROUTE("M8 6H16Q22 6 22 10Q22 14 16 14H9Q3 14 3 17Q3 20 9 20H15M8 6a3 3 0 1 1-6 0a3 3 0 1 1 6 0M15 17L19 20L15 23"),
    ARROW("M20 12H4M11 5L4 12L11 19"),
    PIN("M12 22Q4 14 4 10A8 8 0 1 1 20 10Q20 14 12 22ZM15 10a3 3 0 1 1-6 0a3 3 0 1 1 6 0"),
    COPY("M9 8H21V21H9ZM15 5V3H3V16H6"),
    PLUS("M4 12H20M12 4V20"), MINUS("M4 12H20"),
    NEXT("M9 5L16 12L9 19"),
    GO("M3 11L21 3L13 21L11 13Z"),
    STOP("M5 5H19V19H5Z")
}

class LineIcon(symbol:Symbol, tint:Int, private val size:Int):Drawable() {
    private val shape=PathParser.createPathFromPathData(symbol.data)!!
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color=tint
        style=Paint.Style.STROKE
        strokeWidth=1.85f
        strokeJoin=Paint.Join.ROUND
        strokeCap=Paint.Cap.ROUND
    }
    init { setBounds(0,0,size,size) }
    override fun getIntrinsicWidth()=size
    override fun getIntrinsicHeight()=size
    override fun draw(canvas:Canvas) {
        val checkpoint=canvas.save()
        canvas.translate(bounds.left.toFloat(),bounds.top.toFloat())
        canvas.scale(bounds.width()/24f,bounds.height()/24f)
        canvas.drawPath(shape,pen)
        canvas.restoreToCount(checkpoint)
    }
    override fun setAlpha(alpha:Int) { pen.alpha=alpha; invalidateSelf() }
    override fun setColorFilter(filter:ColorFilter?) { pen.colorFilter=filter; invalidateSelf() }
    @Deprecated("Android ignores drawable opacity")
    override fun getOpacity()=PixelFormat.TRANSLUCENT
}
