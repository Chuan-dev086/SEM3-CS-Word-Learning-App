package com.example.word_learning

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.word_learning.database.WordDao
import com.example.word_learning.database.WordDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class WordDetailsActivity : AppCompatActivity() {

    private var wordId: Int = -1
    private lateinit var wordDao: WordDao

    private lateinit var tvTitle: TextView
    private lateinit var tvMeaning: TextView
    private lateinit var tvSynonyms: TextView
    private lateinit var tvDetails: TextView

    private lateinit var btnDone: Button
    private lateinit var btnUpdate: Button
    private lateinit var btnDelete: Button

    // Keeps track of the current loading operation.
    private var loadJob: Job? = null

    // Prevents actions while a database operation is running.
    private var isProcessing = false

    // oncreate lifefcyle function
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_word_details)

        // Adjust the screen padding for system bars (HC).
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            // Get the dimensions of the system bars (status bar and navigation bar).
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            // Apply the system bar sizes as padding so content isn't hidden behind them.
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            // Return the insets so child views can also receive them if needed.
            insets
        }


        // ! Retrieve the selected word ID from MainActivity.
        wordId = intent.getIntExtra("WORD_ID", -1)

        // if word doesn't exist then immediatley stop the program
        if (wordId == -1) {
            finish()
            return
        }

        // * Connect to the existing Room database.
        wordDao = WordDatabase
            .getDatabase(applicationContext)
            .wordDao()

        // Connect Kotlin variables to XML views.
        tvTitle = findViewById(R.id.tvDetailTitle)
        tvMeaning = findViewById(R.id.tvDetailMeaning)
        tvSynonyms = findViewById(R.id.tvDetailSynonyms)
        tvDetails = findViewById(R.id.tvDetailDetails)

        btnDone = findViewById(R.id.btnMarkDone)
        btnUpdate = findViewById(R.id.btnUpdateWord)
        btnDelete = findViewById(R.id.btnDeleteWord)

        val btnBack = findViewById<Button>(R.id.btnBack)

        // Disable actions until the word has loaded.
        setActionButtonsEnabled(false)

        // ! Mark as completed or move back to new words with confirmation.
        btnDone.setOnClickListener {

            if (isProcessing) return@setOnClickListener // stop the program if a previous operation is running

            val isUndone = btnDone.text.toString() == "Undone"
            val message = if (isUndone) {
                "Do you want to move this word back to new list?"
            } else {
                "Do you want to move this word to completed list"
            }

            showConfirmDialog(
                title = "Are you sure?",
                message = message,
                leftText = "Yes",
                leftColor = "#1DA1F2",
                rightText = "No",
                rightColor = "#1DA1F2",
                onLeftClick = {
                    if (isProcessing) return@showConfirmDialog

                    isProcessing = true // prevents spam submission
                    setActionButtonsEnabled(false)

                    // continues and change the completion status if user press confirm
                    lifecycleScope.launch {
                        try {
                            val word = wordDao.getWordById(wordId)

                            if (word != null) {

                                // ! Reverse the current completion status.
                                val newStatus = !word.isCompleted

                                wordDao.updateCompletion(wordId, newStatus)

                                Toast.makeText(
                                    this@WordDetailsActivity,
                                    if (newStatus) "Word completed!"
                                    else "Moved back to new words.",
                                    Toast.LENGTH_SHORT
                                ).show()

                                finish()

                            } else {
                                Toast.makeText(
                                    this@WordDetailsActivity,
                                    "Word not found.",
                                    Toast.LENGTH_SHORT
                                ).show()

                                finish()
                            }

                        } catch (e: CancellationException) {
                            throw e

                        } catch (e: Exception) {
                            Toast.makeText(
                                this@WordDetailsActivity,
                                "Failed to update word status.",
                                Toast.LENGTH_SHORT
                            ).show()

                        } finally {
                            isProcessing = false
                            setActionButtonsEnabled(true)
                        }
                    }
                }
            )
        }

        // * Open AddWordActivity to update the selected word.
        btnUpdate.setOnClickListener {

            if (isProcessing) return@setOnClickListener

            val updateIntent = Intent(
                this,
                AddWordActivity::class.java
            )

            updateIntent.putExtra("WORD_ID", wordId)
            startActivity(updateIntent)
        }

        // ! Ask for confirmation before permanently deleting a word.
        btnDelete.setOnClickListener {

            if (isProcessing) return@setOnClickListener

            showConfirmDialog(
                title = "Are you sure?",
                message = "You want to delete this word? Action can not be undone.",
                leftText = "Cancel",
                leftColor = "#1DA1F2",
                rightText = "Delete",
                rightColor = "#CC0000",
                onRightClick = {
                    if (isProcessing) return@showConfirmDialog

                    isProcessing = true
                    setActionButtonsEnabled(false)

                    lifecycleScope.launch {
                        try {
                            val word = wordDao.getWordById(wordId)

                            // deletes the word if it exist
                            if (word != null) {
                                wordDao.deleteWord(word)
                            }

                            Toast.makeText(
                                this@WordDetailsActivity,
                                "Word deleted.",
                                Toast.LENGTH_SHORT
                            ).show()

                            finish()

                        } catch (e: CancellationException) {
                            throw e

                        } catch (e: Exception) {
                            Toast.makeText(
                                this@WordDetailsActivity,
                                "Failed to delete word.",
                                Toast.LENGTH_SHORT
                            ).show()

                        } finally {
                            isProcessing = false
                            setActionButtonsEnabled(true)
                        }
                    }
                }
            )
        }

        // Return to the previous screen.
        btnBack.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()

        // ! Reload details when returning from the update screen.
        loadWordDetails()
    }

    private fun loadWordDetails() {

        // Cancel an older loading operation if one is still running.
        loadJob?.cancel()

        loadJob = lifecycleScope.launch {

            try {
                val word = wordDao.getWordById(wordId)

                // if word doesn't exists auto return
                if (word == null) {
                    Toast.makeText(
                        this@WordDetailsActivity,
                        "Word not found.",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()
                    return@launch
                }

// Display the word information. (HC)
                tvTitle.text = word.title
                tvMeaning.text = word.meaning

// Display fallback text when optional fields are empty. (HC)
                tvSynonyms.text = word.synonyms.ifBlank {
                    "No synonyms added."
                }

                tvDetails.text = word.details.ifBlank {
                    "No additional details."
                }

// Update the button text based on completion status. (HC)
                btnDone.text = if (word.isCompleted) {
                    "Undone"
                } else {
                    "Done"
                }

                // * Allow interaction after successful loading.
                if (!isProcessing) {
                    setActionButtonsEnabled(true)
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Toast.makeText(
                    this@WordDetailsActivity,
                    "Failed to load word details.",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
        }
    }

    // ! Enable or disable all buttons that modify the word.
    private fun setActionButtonsEnabled(enabled: Boolean) {
        btnDone.isEnabled = enabled
        btnUpdate.isEnabled = enabled
        btnDelete.isEnabled = enabled
    }

    // Show a reusable rounded confirmation dialog matching the mockup. (HC)
    private fun showConfirmDialog(
        title: String,
        message: String,
        leftText: String,
        leftColor: String,
        rightText: String,
        rightColor: String,
        onLeftClick: (() -> Unit)? = null,
        onRightClick: (() -> Unit)? = null
    ) {
        // Inflate the custom dialog layout and bind its views.
        val dialogView = layoutInflater.inflate(R.layout.dialog_confirm, null)
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val tvDialogMessage = dialogView.findViewById<TextView>(R.id.tvDialogMessage)
        val btnLeft = dialogView.findViewById<Button>(R.id.btnDialogLeft)
        val btnRight = dialogView.findViewById<Button>(R.id.btnDialogRight)

        // Set the dialog title and message text.
        tvDialogTitle.text = title
        tvDialogMessage.text = message

        // Configure the left button text and background tint color.
        btnLeft.text = leftText
        btnLeft.backgroundTintList = ColorStateList.valueOf(Color.parseColor(leftColor))

        // Configure the right button text and background tint color.
        btnRight.text = rightText
        btnRight.backgroundTintList = ColorStateList.valueOf(Color.parseColor(rightColor))

        // Build the AlertDialog using the custom view.
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Remove the default dialog window background so custom rounded corners show properly.
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // Dismiss the dialog and trigger the left button callback when clicked.
        btnLeft.setOnClickListener {
            dialog.dismiss()
            onLeftClick?.invoke()
        }

        // Dismiss the dialog and trigger the right button callback when clicked.
        btnRight.setOnClickListener {
            dialog.dismiss()
            onRightClick?.invoke()
        }

        // Display the configured dialog on screen.
        dialog.show()
    }
}