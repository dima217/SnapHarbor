package com.example.snapharbor.activities.ui

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.snapharbor.R
import com.example.snapharbor.network.smb.SmbFileInfo
import java.util.Locale

class SmbFileAdapter(
    private val onFileClick: (SmbFileInfo) -> Unit
) : RecyclerView.Adapter<SmbFileAdapter.FileViewHolder>() {

    private val files = mutableListOf<SmbFileInfo>()

    @SuppressLint("NotifyDataSetChanged")
    fun submitList(items: Array<SmbFileInfo>) {
        files.clear()
        files.addAll(items)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): FileViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_smb_file, parent, false)

        return FileViewHolder(view)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        holder.bind(files[position])
    }

    override fun getItemCount(): Int = files.size

    inner class FileViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val icon: ImageView =
            itemView.findViewById(R.id.fileIcon)

        private val name: TextView =
            itemView.findViewById(R.id.fileName)

        private val size: TextView =
            itemView.findViewById(R.id.fileSize)

        private val arrow: ImageView =
            itemView.findViewById(R.id.arrowIcon)

        fun bind(file: SmbFileInfo) {
            name.text = file.name

            if (file.isDirectory) {
                icon.setImageResource(R.drawable.ic_folder)
                size.text = "Папка"
                arrow.visibility = View.VISIBLE
            } else {
                icon.setImageResource(R.drawable.ic_file)
                size.text = formatSize(file.size)
                arrow.visibility = View.GONE
            }

            itemView.setOnClickListener {
                onFileClick(file)
            }
        }
    }

    private fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes Б"

        val units = arrayOf("КБ", "МБ", "ГБ", "ТБ")
        var value = bytes.toDouble() / 1024
        var index = 0

        while (value >= 1024 && index < units.lastIndex) {
            value /= 1024
            index++
        }

        return String.format(
            Locale.getDefault(),
            "%.1f %s",
            value,
            units[index]
        )
    }
}