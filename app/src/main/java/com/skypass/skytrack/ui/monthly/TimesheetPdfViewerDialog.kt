package com.skypass.skytrack.ui.monthly

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyOutlineButton
import com.skypass.skytrack.ui.components.SkyPrimaryButton
import com.skypass.skytrack.ui.components.SkyTopBar
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Full-screen PDF preview (the "Monthly timesheet" and "Payslip" screens of the design): the document as a paper
 * card with Share plus Open in another app (timesheet) or Save (payslip).
 */
@Composable
fun TimesheetPdfViewerDialog(
    pdfFile: File,
    monthTitle: String,
    employeeName: String,
    onDismiss: () -> Unit,
    // Also used for payslips; defaults keep the timesheet wording
    documentLabel: String = "Timesheet",
    shareSubject: String = "Monthly Timesheet - $monthTitle"
) {
    val c = SkyTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isPayslip = documentLabel != "Timesheet"
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var renderError by remember { mutableStateOf<String?>(null) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out -> pdfFile.inputStream().use { it.copyTo(out) } }
                        ?: error("no stream")
                }.isSuccess
            }
            Toast.makeText(context, if (ok) "$documentLabel saved" else "Couldn't save the $documentLabel", Toast.LENGTH_SHORT).show()
        }
    }
    val fileName = "${documentLabel}_${monthTitle.replace(' ', '_')}.pdf"

    LaunchedEffect(pdfFile) {
        isLoading = true
        renderError = null
        try {
            pages = withContext(Dispatchers.IO) { renderPdfToBitmaps(pdfFile) }
        } catch (e: Exception) {
            renderError = e.message ?: "Failed to render PDF preview"
        } finally {
            isLoading = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false, decorFitsSystemWindows = false)
    ) {
        // Edge-to-edge dialog window: keep status/nav bar icons readable on the themed background
        val dialogView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { window ->
                androidx.core.view.WindowCompat.getInsetsController(window, dialogView).apply {
                    isAppearanceLightStatusBars = !c.isDark
                    isAppearanceLightNavigationBars = !c.isDark
                }
            }
        }
        Column(Modifier.fillMaxSize().background(c.bg).systemBarsPadding()) {
            SkyTopBar(
                title = if (isPayslip) documentLabel else "Monthly timesheet",
                onBack = onDismiss,
                modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 16.dp)
            )

            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    isLoading -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = c.red, strokeWidth = 2.dp, modifier = Modifier.size(32.dp))
                        Text("Preparing the ${documentLabel.lowercase()}…", style = SkyType.body, color = c.text2)
                    }
                    renderError != null -> Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Couldn't show the preview", style = SkyType.cardTitle, color = c.text)
                        Text(
                            "You can still open it in another app or share it.",
                            style = SkyType.body, color = c.text2, textAlign = TextAlign.Center
                        )
                    }
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(pages) { index, bitmap ->
                            PdfPageCard(bitmap, index + 1, pages.size)
                        }
                        if (isPayslip) {
                            item {
                                Text(
                                    "Open in another app",
                                    style = SkyType.button14,
                                    color = c.red,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) { openPdfInExternalViewer(context, pdfFile) }
                                        .padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val share = { sharePdfFile(context, pdfFile, shareSubject, documentLabel) }
                if (isPayslip) {
                    SkyOutlineButton("Share", onClick = share, modifier = Modifier.weight(1f), icon = SkyIcons.share, height = 52.dp)
                    SkyPrimaryButton("Save", onClick = { saveLauncher.launch(fileName) }, modifier = Modifier.weight(1f), icon = SkyIcons.download)
                } else {
                    SkyPrimaryButton("Share", onClick = share, modifier = Modifier.weight(1f), icon = SkyIcons.share)
                    SkyOutlineButton(
                        "Open with…",
                        onClick = { openPdfInExternalViewer(context, pdfFile) },
                        modifier = Modifier.weight(1f),
                        height = 52.dp
                    )
                }
            }
        }
    }
}

/** One rendered page on a white "paper" card; the page count sits under it when there is more than one */
@Composable
private fun PdfPageCard(bitmap: Bitmap, pageIndex: Int, totalPages: Int) {
    val c = SkyTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color.White)
                .border(1.dp, c.border, shape)
                .padding(8.dp)
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Page $pageIndex",
                modifier = Modifier.fillMaxWidth().aspectRatio(bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1))
            )
        }
        if (totalPages > 1) Text("Page $pageIndex of $totalPages", style = SkyType.caption, color = c.text3)
    }
}

/**
 * Renders all pages of a PDF file to a list of Android Bitmaps using standard PdfRenderer.
 */
private fun renderPdfToBitmaps(pdfFile: File): List<Bitmap> {
    val bitmaps = mutableListOf<Bitmap>()
    var pfd: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null

    try {
        pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        renderer = PdfRenderer(pfd)
        val pageCount = renderer.pageCount

        // 2.0x scale gives crisp text on mobile screens
        val scale = 2.0f

        for (i in 0 until pageCount) {
            val page = renderer.openPage(i)
            val width = (page.width * scale).toInt()
            val height = (page.height * scale).toInt()

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(AndroidColor.WHITE)

            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()

            bitmaps.add(bitmap)
        }
    } finally {
        try {
            renderer?.close()
        } catch (_: Exception) {}
        try {
            pfd?.close()
        } catch (_: Exception) {}
    }

    return bitmaps
}

/**
 * Launches an external PDF viewer intent using FileProvider.
 */
fun openPdfInExternalViewer(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chooser = Intent.createChooser(intent, "Open Timesheet PDF")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "No PDF viewer application found on device. PDF saved to cache.",
            Toast.LENGTH_LONG
        ).show()
    }
}

/**
 * Shares the PDF file via Android Share Sheet using FileProvider.
 */
fun sharePdfFile(context: Context, file: File, subject: String, documentLabel: String = "Timesheet") {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(
                Intent.EXTRA_TEXT,
                if (documentLabel == "Timesheet") "Here is the SkyTrack Monthly Attendance Timesheet PDF." else "Here is the SkyTrack $documentLabel PDF."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(intent, "Share $documentLabel PDF")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "Unable to share PDF: ${e.message}",
            Toast.LENGTH_SHORT
        ).show()
    }
}
