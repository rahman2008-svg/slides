package com.example.utils

import android.graphics.*
import com.example.data.Slide
import com.example.data.SlideElement

object SlideRenderer {
    fun renderSlide(canvas: Canvas, slide: Slide, width: Int, height: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        
        // 1. Render Background
        if (slide.backgroundType == "GRADIENT") {
            val startColor = try { Color.parseColor(slide.backgroundGradientStart) } catch (e: Exception) { Color.BLUE }
            val endColor = try { Color.parseColor(slide.backgroundGradientEnd) } catch (e: Exception) { Color.CYAN }
            val shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), startColor, endColor, Shader.TileMode.CLAMP)
            paint.shader = shader
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.shader = null
        } else {
            val bgColor = try { Color.parseColor(slide.backgroundColorHex) } catch (e: Exception) { Color.WHITE }
            paint.color = bgColor
            paint.style = Paint.Style.FILL
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        }

        // 2. Render Elements
        for (element in slide.elements) {
            val elX = element.xPercent * width
            val elY = element.yPercent * height
            val elW = element.widthPercent * width
            val elH = element.heightPercent * height

            when (element.type) {
                "TEXT" -> {
                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = try { Color.parseColor(element.textColorHex) } catch (e: Exception) { Color.BLACK }
                        textSize = element.fontSize * (width / 800f) // Scale font size dynamically based on width
                        typeface = if (element.isBold && element.isItalic) {
                            Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                        } else if (element.isBold) {
                            Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        } else if (element.isItalic) {
                            Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                        } else {
                            Typeface.DEFAULT
                        }
                        if (element.isUnderline) {
                            isUnderlineText = true
                        }
                    }

                    val textLines = element.text.split("\n")
                    var currentY = elY + textPaint.textSize
                    val lineHeight = textPaint.textSize * 1.25f

                    for (line in textLines) {
                        val formattedLine = if (element.hasBullet) "• $line" else line
                        val textWidth = textPaint.measureText(formattedLine)
                        val drawX = when (element.alignment) {
                            "CENTER" -> elX + (elW - textWidth) / 2f
                            "RIGHT" -> elX + elW - textWidth
                            else -> elX
                        }
                        if (currentY <= elY + elH + 100f) { // allowance for multiline overflow
                            canvas.drawText(formattedLine, drawX, currentY, textPaint)
                        }
                        currentY += lineHeight
                    }
                }
                "SHAPE" -> {
                    val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = try { Color.parseColor(element.shapeColorHex) } catch (e: Exception) { Color.RED }
                        style = if (element.shapeFill) Paint.Style.FILL else Paint.Style.STROKE
                        strokeWidth = 6f
                    }
                    when (element.shapeType) {
                        "CIRCLE" -> {
                            val radius = minOf(elW, elH) / 2f
                            canvas.drawCircle(elX + elW / 2f, elY + elH / 2f, radius, shapePaint)
                        }
                        "RECTANGLE" -> {
                            canvas.drawRect(elX, elY, elX + elW, elY + elH, shapePaint)
                        }
                        "ARROW" -> {
                            val path = Path().apply {
                                moveTo(elX, elY + elH / 2f)
                                lineTo(elX + elW * 0.65f, elY + elH / 2f)
                                lineTo(elX + elW * 0.65f, elY)
                                lineTo(elX + elW, elY + elH / 2f)
                                lineTo(elX + elW * 0.65f, elY + elH)
                                lineTo(elX + elW * 0.65f, elY + elH * 0.7f)
                                lineTo(elX, elY + elH * 0.7f)
                                close()
                            }
                            canvas.drawPath(path, shapePaint)
                        }
                        "LINE" -> {
                            canvas.drawLine(elX, elY, elX + elW, elY + elH, shapePaint)
                        }
                    }
                }
                "CHART" -> {
                    val chartPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                    val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.GRAY
                        strokeWidth = 4f
                    }
                    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.DKGRAY
                        textSize = 11f * (width / 800f)
                    }

                    if (element.chartType == "BAR") {
                        canvas.drawLine(elX, elY + elH, elX + elW, elY + elH, axisPaint)
                        canvas.drawLine(elX, elY, elX, elY + elH, axisPaint)

                        val numBars = element.chartValues.size
                        if (numBars > 0) {
                            val barW = (elW * 0.7f) / numBars
                            val gap = (elW * 0.3f) / (numBars + 1)
                            val maxValue = element.chartValues.maxOrNull() ?: 100f
                            val activeMax = if (maxValue == 0f) 100f else maxValue

                            for (i in 0 until numBars) {
                                val valPercent = element.chartValues[i] / activeMax
                                val barH = elH * 0.8f * valPercent
                                val barX = elX + gap + i * (barW + gap)
                                val barY = elY + elH - barH

                                chartPaint.color = try { Color.parseColor(element.chartColorHex) } catch (e: Exception) { Color.GREEN }
                                canvas.drawRect(barX, barY, barX + barW, elY + elH, chartPaint)

                                if (i < element.chartLabels.size) {
                                    val label = element.chartLabels[i]
                                    val labelW = labelPaint.measureText(label)
                                    canvas.drawText(label, barX + (barW - labelW) / 2f, elY + elH + labelPaint.textSize * 1.3f, labelPaint)
                                }
                            }
                        }
                    } else if (element.chartType == "PIE") {
                        val sum = element.chartValues.sum()
                        val activeSum = if (sum == 0f) 1f else sum
                        var startAngle = 0f
                        val size = minOf(elW, elH)
                        val rectF = RectF(elX, elY, elX + size, elY + size)
                        val centerDx = (elW - size) / 2f
                        rectF.offset(centerDx, 0f)

                        val colors = listOf("#3B82F6", "#10B981", "#F59E0B", "#EC4899", "#8B5CF6", "#EF4444")
                        for (i in element.chartValues.indices) {
                            val sweepAngle = (element.chartValues[i] / activeSum) * 360f
                            chartPaint.color = try { Color.parseColor(colors[i % colors.size]) } catch (e: Exception) { Color.BLUE }
                            canvas.drawArc(rectF, startAngle, sweepAngle, true, chartPaint)
                            startAngle += sweepAngle
                        }
                    } else if (element.chartType == "LINE") {
                        canvas.drawLine(elX, elY + elH, elX + elW, elY + elH, axisPaint)
                        canvas.drawLine(elX, elY, elX, elY + elH, axisPaint)

                        val numPts = element.chartValues.size
                        if (numPts > 1) {
                            val stepX = elW / (numPts - 1)
                            val maxValue = element.chartValues.maxOrNull() ?: 100f
                            val activeMax = if (maxValue == 0f) 100f else maxValue
                            
                            val path = Path()
                            chartPaint.color = try { Color.parseColor(element.chartColorHex) } catch (e: Exception) { Color.BLUE }
                            chartPaint.style = Paint.Style.STROKE
                            chartPaint.strokeWidth = 5f
                            
                            for (i in 0 until numPts) {
                                val px = elX + i * stepX
                                val py = elY + elH - (element.chartValues[i] / activeMax) * (elH * 0.8f)
                                if (i == 0) {
                                    path.moveTo(px, py)
                                } else {
                                    path.lineTo(px, py)
                                }
                                
                                val ptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = try { Color.parseColor(element.chartColorHex) } catch (e: Exception) { Color.BLUE }
                                    style = Paint.Style.FILL
                                }
                                canvas.drawCircle(px, py, 8f, ptPaint)

                                if (i < element.chartLabels.size) {
                                    val label = element.chartLabels[i]
                                    val labelW = labelPaint.measureText(label)
                                    canvas.drawText(label, px - labelW / 2f, elY + elH + labelPaint.textSize * 1.3f, labelPaint)
                                }
                            }
                            canvas.drawPath(path, chartPaint)
                        }
                    }
                }
            }
        }
    }
}
