
package com.example.word_learning

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.word_learning.database.Word
// ! wordAdapter is only responsible for displaying your words in a list of cards
class WordAdapter(
    private val onWordClick: (Word) -> Unit
) : ListAdapter<Word, WordAdapter.WordViewHolder>(WordDiffCallback()) {

    // * defines the appearance of all vocabulary card
    class WordViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val title: TextView = itemView.findViewById(R.id.tvWordTitle)
        val meaning: TextView = itemView.findViewById(R.id.tvWordMeaning)
        val synonyms: TextView = itemView.findViewById(R.id.tvWordSynonyms)
    }

    // ? create a brand new empty card
    override fun onCreateViewHolder(
        parent: ViewGroup, // RecyclerView itself
        viewType: Int
    ): WordViewHolder {
        val view = LayoutInflater.from(parent.context) //builds a live Android View object for one word card in memory
            .inflate(R.layout.item_word, parent, false)

        return WordViewHolder(view)
    }

    // ! responsibility is to put the correct data into an existing card.
    override fun onBindViewHolder(
        holder: WordViewHolder,
        position: Int
    ) {
        val word = getItem(position)

        holder.title.text = word.title
        holder.meaning.text = "Meaning: ${word.meaning}"
        holder.synonyms.text = "Synonyms: ${word.synonyms}"

        // ? make the card clickable
        holder.itemView.setOnClickListener {
            onWordClick(word)
        }
    }

    // ! submit new words to ListAdapter
    fun updateWords(newWords: List<Word>) {
        submitList(newWords)
    }

    // * runs automactically everytime updateWords runs and compare two items
    class WordDiffCallback : DiffUtil.ItemCallback<Word>() {

        override fun areItemsTheSame( // check if id record are the same in db
            oldItem: Word,
            newItem: Word
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame( //check if contents are the same
            oldItem: Word,
            newItem: Word
        ): Boolean {
            return oldItem == newItem
        }
    }
}
