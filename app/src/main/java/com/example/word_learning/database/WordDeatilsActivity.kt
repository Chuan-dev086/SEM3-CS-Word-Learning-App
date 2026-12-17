package com.example.word_learning

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.word_learning.database.WordDao
import com.example.word_learning.database.WordDatabase
import kotlinx.coroutines.launch
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class WordDetailsActivity : AppCompatActivity() {

    private var wordId: Int = -1
    private lateinit var wordDao: WordDao
    private lateinit var tvTitle: TextView
    private lateinit var tvMeaning: TextView
    private lateinit var tvSynonyms: TextView
    private lateinit var tvDetails: TextView
    private lateinit var btnDone: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_word_details)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        wordId = intent.getIntExtra("WORD_ID", -1)

        if (wordId == -1) {
            finish()
            return
        }

        wordDao = WordDatabase
            .getDatabase(applicationContext)
            .wordDao()

        tvTitle = findViewById(R.id.tvDetailTitle)
        tvMeaning = findViewById(R.id.tvDetailMeaning)
        tvSynonyms = findViewById(R.id.tvDetailSynonyms)
        tvDetails = findViewById(R.id.tvDetailDetails)

        btnDone = findViewById(R.id.btnMarkDone)
        val btnUpdate = findViewById<Button>(R.id.btnUpdateWord)
        val btnDelete = findViewById<Button>(R.id.btnDeleteWord)
        val btnBack = findViewById<Button>(R.id.btnBack)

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

    override fun onResume() {
        super.onResume()
        loadWordDetails()
    }

    private fun loadWordDetails() {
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

            btnDone.text = if (word.isCompleted) "Undone" else "Done"
        }
    }
}