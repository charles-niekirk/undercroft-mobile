package live.undercroft.app.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberTextSharer(): TextSharer {
    val host = LocalUIViewController.current
    return remember(host) { TextSharer { text -> present(host, text) } }
}

@OptIn(ExperimentalForeignApi::class)
private fun present(
    host: UIViewController,
    text: String,
) {
    // Present from whatever is already on top, or UIKit refuses.
    var top = host
    while (true) top = top.presentedViewController ?: break
    val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
    // An iPad shows the sheet as a popover, which needs an anchor. iPhones have no popover.
    sheet.popoverPresentationController?.let { popover ->
        popover.sourceView = top.view
        top.view.bounds.useContents {
            popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0)
        }
        popover.permittedArrowDirections = 0uL
    }
    top.presentViewController(sheet, animated = true, completion = null)
}
