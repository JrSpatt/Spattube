package com.deniscerri.ytdl.util

import android.app.Activity
import android.content.DialogInterface
import android.widget.Button
import java.io.File
import com.deniscerri.ytdl.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object MediaActions {
    fun openOrShareFiles(context: Activity, paths: List<String>, isOpen: Boolean) {
        if (paths.size <= 1) {
            if (isOpen && paths.isNotEmpty()) {
                FileUtil.openFileIntent(context, paths.first())
            } else {
                FileUtil.shareFileIntent(context, paths)
            }
        } else {
            showPathChooserDialog(context, paths, isOpen)
        }
    }

    private fun showPathChooserDialog(context: Activity, paths: List<String>, isOpen: Boolean) {
        val names = paths.map { File(it).name }.toTypedArray()
        val checked = BooleanArray(paths.size) { !isOpen }
        var selectedIndex = -1

        val builder = MaterialAlertDialogBuilder(context)
            .setTitle(if (isOpen) context.getString(R.string.open_file) else context.getString(R.string.share))
            .setNegativeButton(context.getString(R.string.cancel), null)
            .setPositiveButton(context.getString(R.string.ok), null)

        var okButton: Button? = null

        if (isOpen) {
            builder.setSingleChoiceItems(names, -1) { _, which ->
                selectedIndex = which
                okButton?.isEnabled = true
            }
        } else {
            builder.setMultiChoiceItems(names, checked) { _, which, isChecked ->
                checked[which] = isChecked
                okButton?.isEnabled = checked.any { it }
            }
            builder.setNeutralButton(context.getString(R.string.toggle_all), null)
        }

        val dialog = builder.create()
        dialog.show()

        val ok = dialog.getButton(DialogInterface.BUTTON_POSITIVE)
        okButton = ok
        ok.isEnabled = !isOpen
        if (!isOpen) {
            dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setOnClickListener {
                val newState = checked.any { !it }
                for (i in checked.indices) {
                    checked[i] = newState
                    dialog.listView.setItemChecked(i, newState)
                }
                ok.isEnabled = newState
            }
        }

        ok.setOnClickListener {
            if (isOpen) {
                if (selectedIndex >= 0) FileUtil.openFileIntent(context, paths[selectedIndex])
            } else {
                val selected = paths.filterIndexed { i, _ -> checked[i] }
                if (selected.isNotEmpty()) FileUtil.shareFileIntent(context, selected)
            }
            dialog.dismiss()
        }
    }

}
