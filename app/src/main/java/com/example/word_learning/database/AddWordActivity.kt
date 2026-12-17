package com.example.word_learning

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.word_learning.database.Word
import com.example.word_learning.database.WordDatabase
import kotlinx.coroutines.launch
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class AddWordActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etMeaning: EditText
    private lateinit var etSynonyms: EditText
    private lateinit var etDetails: EditText

    private var wordId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Enable edge-to-edge display and apply system bar padding to prevent overlap with status/nav bars
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_word)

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

        etTitle = findViewById(R.id.etTitle)
        etMeaning = findViewById(R.id.etMeaning)
        etSynonyms = findViewById(R.id.etSynonyms)
        etDetails = findViewById(R.id.etDetails)

        val btnSave = findViewById<Button>(R.id.btnSaveWord)
        val btnCancel = findViewById<Button>(R.id.btnCancel)

        val wordDao = WordDatabase
            .getDatabase(applicationContext)
            .wordDao()

        wordId = intent.getIntExtra("WORD_ID", -1)

        // Load existing word when editing
        if (wordId != -1) {

            findViewById<TextView>(
                R.id.tvAddWordHeading
            )?.text = "Update Word"
            btnSave.text = "Update"

            lifecycleScope.launch {
                val word = wordDao.getWordById(wordId)

                if (word != null) {
                    etTitle.setText(word.title)
                    etMeaning.setText(word.meaning)
                    etSynonyms.setText(word.synonyms)
                    etDetails.setText(word.details)
                }
            }
        }

        btnSave.setOnClickListener {

            val title = etTitle.text.toString().trim()
            val meaning = etMeaning.text.toString().trim()
            val synonyms = etSynonyms.text.toString().trim()
            val details = etDetails.text.toString().trim()

            if (title.isEmpty() || meaning.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please enter the word title and meaning.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            lifecycleScope.launch {

                if (wordId == -1) {

                    // Insert new word
                    val newWord = Word(
                        title = title,
                        meaning = meaning,
                        synonyms = synonyms,
                        details = details
                    )

                    wordDao.insertWord(newWord)

                } else {

                    // Update existing word
                    val oldWord = wordDao.getWordById(wordId)

                    if (oldWord != null) {
                        val updatedWord = oldWord.copy(
                            title = title,
                            meaning = meaning,
                            synonyms = synonyms,
                            details = details
                        )

                        wordDao.updateWord(updatedWord)
                    }
                }

                Toast.makeText(
                    this@AddWordActivity,
                    if (wordId == -1) "Word saved successfully!"
                    else "Word updated successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
        }

        btnCancel.setOnClickListener {
            finish()
        }
    }
}
