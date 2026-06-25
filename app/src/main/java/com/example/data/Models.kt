package com.example.data

import java.util.UUID

data class Slide(
    val id: String = UUID.randomUUID().toString(),
    val backgroundType: String = "COLOR", // "COLOR", "GRADIENT", "TEMPLATE"
    val backgroundColorHex: String = "#FFFFFF",
    val backgroundGradientStart: String = "#2193b0",
    val backgroundGradientEnd: String = "#6dd5ed",
    val templateId: String = "default", // "education", "business", "resume", "pitch_deck", "report"
    val transitionType: String = "FADE", // "FADE", "SLIDE", "ZOOM", "FLIP"
    val presenterNotes: String = "",
    val voiceNarrationPath: String? = null,
    val elements: List<SlideElement> = emptyList()
)

data class SlideElement(
    val id: String = UUID.randomUUID().toString(),
    val type: String, // "TEXT", "SHAPE", "IMAGE", "CHART"
    val xPercent: Float = 0.1f, // Relative position x (0.0 to 1.0)
    val yPercent: Float = 0.1f, // Relative position y (0.0 to 1.0)
    val widthPercent: Float = 0.8f, // Relative width (0.0 to 1.0)
    val heightPercent: Float = 0.15f, // Relative height (0.0 to 1.0)
    
    // Text properties
    val text: String = "",
    val textColorHex: String = "#1E293B",
    val fontSize: Float = 18f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val alignment: String = "LEFT", // "LEFT", "CENTER", "RIGHT"
    val hasBullet: Boolean = false,
    
    // Shape properties
    val shapeType: String = "RECTANGLE", // "RECTANGLE", "CIRCLE", "ARROW", "LINE"
    val shapeColorHex: String = "#3B82F6",
    val shapeFill: Boolean = true,
    
    // Image properties
    val imagePath: String? = null,
    
    // Chart properties
    val chartType: String = "BAR", // "BAR", "PIE", "LINE"
    val chartLabels: List<String> = listOf("A", "B", "C", "D"),
    val chartValues: List<Float> = listOf(25f, 45f, 15f, 65f),
    val chartColorHex: String = "#10B981"
)

object Templates {
    fun createForTemplate(templateId: String, title: String): List<Slide> {
        return when (templateId) {
            "education" -> listOf(
                Slide(
                    backgroundColorHex = "#F8FAFC",
                    backgroundType = "COLOR",
                    templateId = "education",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.15f,
                            widthPercent = 0.8f,
                            heightPercent = 0.25f,
                            text = title,
                            textColorHex = "#0F172A",
                            fontSize = 32f,
                            isBold = true,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.45f,
                            widthPercent = 0.8f,
                            heightPercent = 0.15f,
                            text = "A Smart Educational Lesson Guide\nNexVora Lab's Ofc",
                            textColorHex = "#475569",
                            fontSize = 18f,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "SHAPE",
                            shapeType = "RECTANGLE",
                            shapeColorHex = "#F59E0B",
                            xPercent = 0.45f,
                            yPercent = 0.65f,
                            widthPercent = 0.1f,
                            heightPercent = 0.02f
                        )
                    )
                ),
                Slide(
                    backgroundColorHex = "#F1F5F9",
                    backgroundType = "COLOR",
                    templateId = "education",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.08f,
                            yPercent = 0.1f,
                            widthPercent = 0.84f,
                            heightPercent = 0.15f,
                            text = "Topic Introduction",
                            textColorHex = "#1E293B",
                            fontSize = 24f,
                            isBold = true
                        ),
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.08f,
                            yPercent = 0.3f,
                            widthPercent = 0.42f,
                            heightPercent = 0.5f,
                            text = "Key Learning Objectives:\n• Master offline presentations\n• Structure slides interactively\n• Render custom vector shapes\n• Analyze performance charts",
                            textColorHex = "#334155",
                            fontSize = 15f
                        ),
                        SlideElement(
                            type = "SHAPE",
                            shapeType = "CIRCLE",
                            shapeColorHex = "#3B82F6",
                            xPercent = 0.6f,
                            yPercent = 0.35f,
                            widthPercent = 0.25f,
                            heightPercent = 0.25f
                        )
                    )
                ),
                Slide(
                    backgroundColorHex = "#F8FAFC",
                    backgroundType = "COLOR",
                    templateId = "education",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.15f,
                            widthPercent = 0.8f,
                            heightPercent = 0.15f,
                            text = "Performance Metric",
                            textColorHex = "#0F172A",
                            fontSize = 24f,
                            isBold = true,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "CHART",
                            chartType = "BAR",
                            chartLabels = listOf("Reading", "Writing", "Logic", "Design"),
                            chartValues = listOf(85f, 70f, 95f, 90f),
                            chartColorHex = "#10B981",
                            xPercent = 0.15f,
                            yPercent = 0.35f,
                            widthPercent = 0.7f,
                            heightPercent = 0.45f
                        )
                    )
                )
            )
            "business" -> listOf(
                Slide(
                    backgroundType = "GRADIENT",
                    backgroundGradientStart = "#0F2027",
                    backgroundGradientEnd = "#203A43",
                    templateId = "business",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.2f,
                            widthPercent = 0.8f,
                            heightPercent = 0.25f,
                            text = title,
                            textColorHex = "#FFFFFF",
                            fontSize = 34f,
                            isBold = true,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.5f,
                            widthPercent = 0.8f,
                            heightPercent = 0.15f,
                            text = "Quarterly Business Review & Strategy Brief",
                            textColorHex = "#CBD5E1",
                            fontSize = 16f,
                            alignment = "CENTER"
                        )
                    )
                ),
                Slide(
                    backgroundType = "GRADIENT",
                    backgroundGradientStart = "#1E293B",
                    backgroundGradientEnd = "#0F172A",
                    templateId = "business",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.08f,
                            yPercent = 0.1f,
                            widthPercent = 0.84f,
                            heightPercent = 0.12f,
                            text = "Financial Growth Overview",
                            textColorHex = "#FFFFFF",
                            fontSize = 22f,
                            isBold = true
                        ),
                        SlideElement(
                            type = "CHART",
                            chartType = "LINE",
                            chartLabels = listOf("Q1", "Q2", "Q3", "Q4"),
                            chartValues = listOf(30f, 45f, 85f, 120f),
                            chartColorHex = "#3B82F6",
                            xPercent = 0.1f,
                            yPercent = 0.28f,
                            widthPercent = 0.8f,
                            heightPercent = 0.5f
                        )
                    )
                ),
                Slide(
                    backgroundType = "GRADIENT",
                    backgroundGradientStart = "#0F172A",
                    backgroundGradientEnd = "#1E293B",
                    templateId = "business",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.15f,
                            widthPercent = 0.8f,
                            heightPercent = 0.15f,
                            text = "Executive Strategy Roadmap",
                            textColorHex = "#FFFFFF",
                            fontSize = 22f,
                            isBold = true,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "SHAPE",
                            shapeType = "RECTANGLE",
                            shapeColorHex = "#3B82F6",
                            xPercent = 0.15f,
                            yPercent = 0.4f,
                            widthPercent = 0.2f,
                            heightPercent = 0.2f
                        ),
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.15f,
                            yPercent = 0.45f,
                            widthPercent = 0.2f,
                            heightPercent = 0.1f,
                            text = "Research",
                            textColorHex = "#FFFFFF",
                            fontSize = 14f,
                            isBold = true,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "SHAPE",
                            shapeType = "ARROW",
                            shapeColorHex = "#F59E0B",
                            xPercent = 0.38f,
                            yPercent = 0.48f,
                            widthPercent = 0.08f,
                            heightPercent = 0.04f
                        ),
                        SlideElement(
                            type = "SHAPE",
                            shapeType = "RECTANGLE",
                            shapeColorHex = "#10B981",
                            xPercent = 0.49f,
                            yPercent = 0.4f,
                            widthPercent = 0.2f,
                            heightPercent = 0.2f
                        ),
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.49f,
                            yPercent = 0.45f,
                            widthPercent = 0.2f,
                            heightPercent = 0.1f,
                            text = "Launch",
                            textColorHex = "#FFFFFF",
                            fontSize = 14f,
                            isBold = true,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "SHAPE",
                            shapeType = "ARROW",
                            shapeColorHex = "#F59E0B",
                            xPercent = 0.72f,
                            yPercent = 0.48f,
                            widthPercent = 0.08f,
                            heightPercent = 0.04f
                        ),
                        SlideElement(
                            type = "SHAPE",
                            shapeType = "CIRCLE",
                            shapeColorHex = "#EC4899",
                            xPercent = 0.82f,
                            yPercent = 0.42f,
                            widthPercent = 0.12f,
                            heightPercent = 0.16f
                        )
                    )
                )
            )
            "resume" -> listOf(
                Slide(
                    backgroundColorHex = "#FAF5FF",
                    backgroundType = "COLOR",
                    templateId = "resume",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.2f,
                            widthPercent = 0.8f,
                            heightPercent = 0.25f,
                            text = "Prince AR Abdur Rahman",
                            textColorHex = "#6B21A8",
                            fontSize = 32f,
                            isBold = true,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.5f,
                            widthPercent = 0.8f,
                            heightPercent = 0.2f,
                            text = "Independent App Developer & Designer\nPassionate about high-fidelity Android products",
                            textColorHex = "#5B21B6",
                            fontSize = 16f,
                            alignment = "CENTER"
                        )
                    )
                ),
                Slide(
                    backgroundColorHex = "#FAF5FF",
                    backgroundType = "COLOR",
                    templateId = "resume",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.08f,
                            yPercent = 0.1f,
                            widthPercent = 0.84f,
                            heightPercent = 0.15f,
                            text = "Skill Distribution",
                            textColorHex = "#6B21A8",
                            fontSize = 24f,
                            isBold = true
                        ),
                        SlideElement(
                            type = "CHART",
                            chartType = "PIE",
                            chartLabels = listOf("Kotlin", "Compose", "Room DB", "UX/UI"),
                            chartValues = listOf(40f, 30f, 15f, 15f),
                            chartColorHex = "#A855F7",
                            xPercent = 0.15f,
                            yPercent = 0.3f,
                            widthPercent = 0.7f,
                            heightPercent = 0.55f
                        )
                    )
                )
            )
            "pitch_deck" -> listOf(
                Slide(
                    backgroundType = "GRADIENT",
                    backgroundGradientStart = "#FC466B",
                    backgroundGradientEnd = "#3F5EFB",
                    templateId = "pitch_deck",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.25f,
                            widthPercent = 0.8f,
                            heightPercent = 0.25f,
                            text = title,
                            textColorHex = "#FFFFFF",
                            fontSize = 36f,
                            isBold = true,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.55f,
                            widthPercent = 0.8f,
                            heightPercent = 0.15f,
                            text = "Next-Generation Disruptive Technology",
                            textColorHex = "#E2E8F0",
                            fontSize = 16f,
                            alignment = "CENTER"
                        )
                    )
                ),
                Slide(
                    backgroundColorHex = "#FFFFFF",
                    backgroundType = "COLOR",
                    templateId = "pitch_deck",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.08f,
                            yPercent = 0.1f,
                            widthPercent = 0.84f,
                            heightPercent = 0.12f,
                            text = "The Opportunity Market Size",
                            textColorHex = "#1E293B",
                            fontSize = 24f,
                            isBold = true
                        ),
                        SlideElement(
                            type = "CHART",
                            chartType = "PIE",
                            chartLabels = listOf("TAM (30B)", "SAM (12B)", "SOM (3B)"),
                            chartValues = listOf(60f, 25f, 15f),
                            chartColorHex = "#3F5EFB",
                            xPercent = 0.15f,
                            yPercent = 0.28f,
                            widthPercent = 0.7f,
                            heightPercent = 0.55f
                        )
                    )
                )
            )
            "report" -> listOf(
                Slide(
                    backgroundColorHex = "#F8FAFC",
                    backgroundType = "COLOR",
                    templateId = "report",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.25f,
                            widthPercent = 0.8f,
                            heightPercent = 0.25f,
                            text = title,
                            textColorHex = "#334155",
                            fontSize = 32f,
                            isBold = true,
                            alignment = "CENTER"
                        ),
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.55f,
                            widthPercent = 0.8f,
                            heightPercent = 0.15f,
                            text = "Official Performance Report • NexVora Lab's Ofc",
                            textColorHex = "#64748B",
                            fontSize = 16f,
                            alignment = "CENTER"
                        )
                    )
                )
            )
            else -> listOf(
                Slide(
                    backgroundColorHex = "#FFFFFF",
                    backgroundType = "COLOR",
                    elements = listOf(
                        SlideElement(
                            type = "TEXT",
                            xPercent = 0.1f,
                            yPercent = 0.35f,
                            widthPercent = 0.8f,
                            heightPercent = 0.3f,
                            text = title,
                            textColorHex = "#1E293B",
                            fontSize = 32f,
                            isBold = true,
                            alignment = "CENTER"
                        )
                    )
                )
            )
        }
    }
}
