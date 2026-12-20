
package com.example.word_learning

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.word_learning.database.Word

class WordAdapter(
    private val onWordClick: (Word) -> Unit
) : ListAdapter<Word, WordAdapter.WordViewHolder>(WordDiffCallback()) {

    class WordViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val title: TextView = itemView.findViewById(R.id.tvWordTitle)
        val meaning: TextView = itemView.findViewById(R.id.tvWordMeaning)
        val synonyms: TextView = itemView.findViewById(R.id.tvWordSynonyms)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): WordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_word, parent, false)

        return WordViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: WordViewHolder,
        position: Int
    ) {
        val word = getItem(position)

        holder.title.text = word.title
        holder.meaning.text = "Meaning: ${word.meaning}"
        holder.synonyms.text = "Synonyms: ${word.synonyms}"

        holder.itemView.setOnClickListener {
            onWordClick(word)
        }
    }

    fun updateWords(newWords: List<Word>) {
        submitList(newWords)
    }

    class WordDiffCallback : DiffUtil.ItemCallback<Word>() {

        override fun areItemsTheSame(
            oldItem: Word,
            newItem: Word
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: Word,
            newItem: Word
        ): Boolean {
            return oldItem == newItem
        }
    }
}
