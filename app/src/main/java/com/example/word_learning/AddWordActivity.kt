
package com.example.word_learning

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.word_learning.database.Word
import com.example.word_learning.database.WordDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class AddWordActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etMeaning: EditText
    private lateinit var etSynonyms: EditText
    private lateinit var etDetails: EditText

    private var wordId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge() // Lets your app draw behind the top status bar and bottom navigation bar for a full-screen look
        setContentView(R.layout.activity_add_word) // adding layout

        // attaches a listener that Android calls whenever system bar sizes are known or change (such as rotating the phone or switching navigation modes) (HC)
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

        val wordDao = WordDatabase // get access to queries and db
            .getDatabase(applicationContext)
            .wordDao()

        wordId = intent.`getIntExtra`("WORD_ID", -1) // getting word id


// ! Load existing word when editing if word exists
        if (wordId != -1) {

            // Change the screen heading and button text. (HC)
            findViewById<TextView>(R.id.tvAddWordHeading)?.text = "Update Word"
            btnSave.text = "Update"

            // ? Prevent updating before the existing word has loaded.
            btnSave.isEnabled = false

            lifecycleScope.launch {
                try {
                    val word = wordDao.getWordById(wordId)

                    // if word isn't empty
                    if (word != null) {

                        // Fill the input fields with the existing word data.
                        etTitle.setText(word.title)
                        etMeaning.setText(word.meaning)
                        etSynonyms.setText(word.synonyms)
                        etDetails.setText(word.details)

                    } else {
                        Toast.makeText(
                            this@AddWordActivity,
                            "Word not found.",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    }

                } catch (e: CancellationException) {
                    // Never swallow coroutine cancellation.
                    throw e

                } catch (e: Exception) {
                    Toast.makeText(
                        this@AddWordActivity,
                        "Failed to load word.",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()

                } finally {
                    // ? Re-enable the button after loading finishes.
                    btnSave.isEnabled = true
                }
            }
        }

        // ! trims and check your input b4 saving
        btnSave.setOnClickListener {

            val title = etTitle.text.toString().trim()
            val meaning = etMeaning.text.toString().trim()
            val synonyms = etSynonyms.text.toString().trim()
            val details = etDetails.text.toString().trim()

            // * Empty checking validation
            if (title.isEmpty() || meaning.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please enter the word title and meaning.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            // ? Prevent spam submissions
            btnSave.isEnabled = false

            lifecycleScope.launch {
                try {

                    // * Check whether another word already has this title. (duplicate checking)
                    // wordId is -1 when adding a new word.
                    val isDuplicate = wordDao.doesWordExist(title, wordId)

                    if (isDuplicate) {
                        Toast.makeText(
                            this@AddWordActivity,
                            "This word already exists!",
                            Toast.LENGTH_SHORT
                        ).show()

                        return@launch
                    }

                    // ! Continue saving or updating if no duplicate is found.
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

                        // ? Update existing word
                        val oldWord = wordDao.getWordById(wordId)
                            ?: throw IllegalStateException("Word not found.")

                        val updatedWord = oldWord.copy(
                            title = title,
                            meaning = meaning,
                            synonyms = synonyms,
                            details = details
                        )

                        wordDao.updateWord(updatedWord)
                    }

                    Toast.makeText(
                        this@AddWordActivity,
                        if (wordId == -1) "Word saved successfully!"
                        else "Word updated successfully!",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()

                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {

                    Toast.makeText(
                        this@AddWordActivity,
                        if (wordId == -1) "Failed to save word."
                        else "Failed to update word.",
                        Toast.LENGTH_SHORT
                    ).show()

                } finally {
                    btnSave.isEnabled = true
                }
            }
        }

        btnCancel.setOnClickListener {
            finish()
        }
    }
}
