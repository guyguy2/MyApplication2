package com.happypuppy.memorylights.ui.share

import com.happypuppy.memorylights.platform.ScoreSharer
import com.happypuppy.memorylights.platform.ShareCardStrings
import com.happypuppy.memorylights.platform.logE
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSAttributedStringKey
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.NSFontAttributeName
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.NSMutableParagraphStyle
import platform.UIKit.NSParagraphStyleAttributeName
import platform.UIKit.NSTextAlignmentCenter
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIBezierPath
import platform.UIKit.UIColor
import platform.UIKit.UIFont
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindowScene
import platform.UIKit.drawInRect
import platform.UIKit.popoverPresentationController
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * Renders a 1080x1080 PNG score card matching Android's ScoreShareHelper and presents
 * `UIActivityViewController` (with iPad popover anchor).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosScoreSharer : ScoreSharer {

    companion object {
        private const val TAG = "IosScoreSharer"
        private const val CARD_SIZE = 1080.0
        private const val FILE_NAME = "memory_lights_score.png"
    }

    override fun shareScore(
        level: Int,
        bestScore: Int,
        is6ButtonMode: Boolean,
        strings: ShareCardStrings,
    ) {
        try {
            val image = renderCard(level, is6ButtonMode, strings)
            val pngData = UIImagePNGRepresentation(image) ?: return
            val path = "${NSTemporaryDirectory()}$FILE_NAME"
            pngData.writeToFile(path, atomically = true)
            val fileUrl = NSURL.fileURLWithPath(path)

            dispatch_async(dispatch_get_main_queue()) {
                val presenter = findTopViewController() ?: return@dispatch_async
                val activityVC = UIActivityViewController(
                    activityItems = listOf(fileUrl, strings.shareMessage),
                    applicationActivities = null,
                )
                activityVC.popoverPresentationController?.let { popover ->
                    popover.sourceView = presenter.view
                    val (w, h) = presenter.view.bounds.useContents { size.width to size.height }
                    popover.sourceRect = CGRectMake(w / 2.0, h * 0.8, 1.0, 1.0)
                }
                presenter.presentViewController(activityVC, animated = true, completion = null)
            }
        } catch (e: Exception) {
            logE(TAG, "Failed to share score on iOS", e)
        }
    }

    private fun renderCard(
        level: Int,
        is6ButtonMode: Boolean,
        strings: ShareCardStrings,
    ): UIImage {
        val renderer = UIGraphicsImageRenderer(size = CGSizeMake(CARD_SIZE, CARD_SIZE))
        return renderer.imageWithActions { _ ->
            UIColor.blackColor.setFill()
            UIBezierPath.bezierPathWithRect(CGRectMake(0.0, 0.0, CARD_SIZE, CARD_SIZE)).fill()

            val accent = colorFromHex(0x4CAF50)
            val white = UIColor.whiteColor
            val gray = colorFromHex(0xB0B0B0)

            drawCenteredText(strings.brand, y = 120.0, size = 60.0, bold = true, color = accent)

            val discs = listOf(
                colorFromHex(0x43A047),
                colorFromHex(0xE53935),
                colorFromHex(0xFDD835),
                colorFromHex(0x1E88E5),
                colorFromHex(0x8E24AA),
                colorFromHex(0xFB8C00),
            )
            val discRadius = 28.0
            val discSpacing = 96.0
            val discY = 280.0
            val discCount = if (is6ButtonMode) 6 else 4
            val rowWidth = discSpacing * (discCount - 1)
            for (i in 0 until discCount) {
                discs[i].setFill()
                val cx = CARD_SIZE / 2.0 - rowWidth / 2.0 + discSpacing * i
                UIBezierPath.bezierPathWithOvalInRect(
                    CGRectMake(cx - discRadius, discY - discRadius, discRadius * 2.0, discRadius * 2.0)
                ).fill()
            }

            drawCenteredText(strings.label, y = 420.0, size = 54.0, bold = false, color = gray)
            drawCenteredText(level.toString(), y = 490.0, size = 300.0, bold = true, color = white)
            drawCenteredText(strings.bestScoreText, y = 800.0, size = 54.0, bold = false, color = white)
            drawCenteredText(strings.modeLabel, y = 900.0, size = 40.0, bold = true, color = accent)

            colorFromHex(0x1F1F1F).setStroke()
            val border = UIBezierPath.bezierPathWithRoundedRect(
                CGRectMake(8.0, 8.0, CARD_SIZE - 16.0, CARD_SIZE - 16.0),
                cornerRadius = 32.0,
            )
            border.lineWidth = 4.0
            border.stroke()
        }
    }

    private fun drawCenteredText(
        text: String,
        y: Double,
        size: Double,
        bold: Boolean,
        color: UIColor,
    ) {
        val style = NSMutableParagraphStyle().apply {
            setAlignment(NSTextAlignmentCenter)
        }
        val font = if (bold) UIFont.boldSystemFontOfSize(size) else UIFont.systemFontOfSize(size)
        val attrs: Map<Any?, Any> = mapOf(
            NSFontAttributeName to font,
            NSForegroundColorAttributeName to color,
            NSParagraphStyleAttributeName to style,
        )
        NSString.create(string = text).drawInRect(
            rect = CGRectMake(40.0, y, CARD_SIZE - 80.0, size * 1.4),
            withAttributes = attrs,
        )
    }

    private fun colorFromHex(rgb: Int): UIColor {
        val r = ((rgb shr 16) and 0xFF) / 255.0
        val g = ((rgb shr 8) and 0xFF) / 255.0
        val b = (rgb and 0xFF) / 255.0
        return UIColor(red = r, green = g, blue = b, alpha = 1.0)
    }

    private fun findTopViewController(): UIViewController? {
        val scene = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: return null
        var vc = scene.keyWindow?.rootViewController ?: return null
        while (vc.presentedViewController != null) {
            vc = vc.presentedViewController!!
        }
        return vc
    }
}
