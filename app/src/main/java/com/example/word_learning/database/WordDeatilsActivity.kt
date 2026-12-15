
package com.example.word_learning

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.word_learning.database.WordDatabase
import kotlinx.coroutines.launch

class WordDetailsActivity : AppCompatActivity() {

    private var wordId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_word_details)

        wordId = intent.getIntExtra("WORD_ID", -1)

        if (wordId == -1) {
            finish()
            return
        }

        val wordDao = WordDatabase
            .getDatabase(applicationContext)
            .wordDao()

        val tvTitle = findViewById<TextView>(R.id.tvDetailTitle)
        val tvMeaning = findViewById<TextView>(R.id.tvDetailMeaning)
        val tvSynonyms = findViewById<TextView>(R.id.tvDetailSynonyms)
        val tvDetails = findViewById<TextView>(R.id.tvDetailDetails)

        val btnDone = findViewById<Button>(R.id.btnMarkDone)
        val btnUpdate = findViewById<Button>(R.id.btnUpdateWord)
        val btnDelete = findViewById<Button>(R.id.btnDeleteWord)
        val btnBack = findViewById<Button>(R.id.btnBack)

        // Load word details
        lifecycleScope.launch {
            val word = wordDao.getWordById(wordId)

            if (word == null) {
                Toast.makeText(
                    this@WordDetailsActivity,
                    "Word not found.",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
                return@launch
            }

            tvTitle.text = word.title
            tvMeaning.text = word.meaning
            tvSynonyms.text = word.synonyms.ifBlank { "No synonyms added." }
            tvDetails.text = word.details.ifBlank { "No additional details." }

            if (word.isCompleted) {
                btnDone.text = "Mark as New"
            }
        }

        // Mark as completed or move back to new words
        btnDone.setOnClickListener {
            lifecycleScope.launch {
                val word = wordDao.getWordById(wordId)

                if (word != null) {
                    wordDao.updateCompletion(
                        wordId,
                        !word.isCompleted
                    )

                    Toast.makeText(
                        this@WordDetailsActivity,
                        if (!word.isCompleted) "Word completed!" else "Moved back to new words.",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()
                }
            }
        }

        btnUpdate.setOnClickListener {
            val intent = android.content.Intent(
                this,
                AddWordActivity::class.java
            )

            intent.putExtra("WORD_ID", wordId)
            startActivity(intent)
        }

        // Delete with confirmation
        btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Word")
                .setMessage("Are you sure you want to delete this word?")
                .setPositiveButton("Delete") { _, _ ->
                    lifecycleScope.launch {
                        val word = wordDao.getWordById(wordId)

                        if (word != null) {
                            wordDao.deleteWord(word)
                        }

                        Toast.makeText(
                            this@WordDetailsActivity,
                            "Word deleted.",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        btnBack.setOnClickListener {
            finish()
        }
    }
}
