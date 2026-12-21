package com.example.word_learning

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity //base screen
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.word_learning.database.WordDao
import com.example.word_learning.database.WordDatabase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch

class MainActivity : AppCompatActivity() {

    private lateinit var wordDao: WordDao
    private lateinit var wordAdapter: WordAdapter

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var tvEmptyTitle: TextView

    private lateinit var searchEt: EditText
    private lateinit var btnSort: TextView

    private lateinit var tabNewWords: TextView
    private lateinit var tabCompletedWords: TextView
    private lateinit var indicatorNewWords: View
    private lateinit var indicatorCompletedWords: View

    private var searchQuery = ""
    private var sortBy = "date"
    private var ascending = false
    private var showingCompleted = false

    private var wordsJob: Job? = null

    // * oncreate lifecycle function when creating the screen
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState) // Runs AppCompatActivity's own startup logic first

        enableEdgeToEdge() //Lets your app draw behind the top status bar and bottom navigation bar for a full-screen look
        setContentView(R.layout.activity_main)

        wordDao = WordDatabase
            .getDatabase(applicationContext)
            .wordDao() // access database and queries

        recyclerView = findViewById(R.id.recyclerViewWords)
        emptyState = findViewById(R.id.tvEmptyState)
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle)

        searchEt = findViewById(R.id.searchEt)
        btnSort = findViewById(R.id.btnSort)

        tabNewWords = findViewById(R.id.tabNewWords)
        tabCompletedWords = findViewById(R.id.tabCompletedWords)
        indicatorNewWords = findViewById(R.id.indicatorNewWords)
        indicatorCompletedWords = findViewById(R.id.indicatorCompletedWords)

        //  Initialize adapter
        wordAdapter = WordAdapter { word ->

            val detailsIntent = Intent(
                this@MainActivity,
                WordDetailsActivity::class.java
            )

            detailsIntent.putExtra("WORD_ID", word.id) // ! attaches the tapped word's database ID to the Intent so WordDetailsActivity knows which word to load from Room once it opens.
            startActivity(detailsIntent) // ? opens details page
        }

        // initalize recyclerView
        recyclerView.layoutManager = LinearLayoutManager(this) // Tells RecyclerView to stack rows vertically
        recyclerView.adapter = wordAdapter //  Hands RecyclerView the adapter that knows your Word data, row XML layout, and click behavior.

        // * Open Add Word screen
        findViewById<Button>(R.id.btnAddWord).setOnClickListener {
            startActivity(
                Intent(this, AddWordActivity::class.java)
            )
        }

        // ? Search words
        searchEt.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?, // text
                start: Int, //index num where the change begin
                count: Int, // number of old char about to replaced
                after: Int // number of new characters about to replace them
            ) {
            }

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int, // number of characters that were replaced
                count: Int // number of new char that were added
            ) {
                searchQuery = s.toString().trim()
                loadWords()
            }

            override fun afterTextChanged(s: Editable?) {} // hands you the live Editable?
        })

        // Sort words
        btnSort.setOnClickListener {
            showSortDialog()
        }

        // New Words tab
        tabNewWords.setOnClickListener {
            showingCompleted = false
            updateTabAppearance()
            loadWords()
        }

        // Completed Words tab
        tabCompletedWords.setOnClickListener {
            showingCompleted = true
            updateTabAppearance()
            loadWords()
        }

        updateTabAppearance()

        // * Apply system bar padding (HC)
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            // Get the dimensions of the system bars (status bar and navigation bar).
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            // Set padding on the root view so content isn't hidden behind system bars.
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            // Return the insets so child views can also receive them if needed.
            insets
        }

        loadWords()
    }

    // ? fetches List<Word> and hands it to wordAdapter
    private fun loadWords() {

        wordsJob?.cancel() // kill wordsJob if not null

        wordsJob = lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) { // launches a new coroutine

                wordDao.getWords( // fetches the list of wordv
                    isCompleted = showingCompleted,
                    searchQuery = searchQuery,
                    sortBy = sortBy,
                    ascending = ascending
                )
                    // ! catch and runs when a error occurs
                    .catch { exception ->

                        if (exception is CancellationException) {
                            throw exception
                        }

                        wordAdapter.updateWords(emptyList())

                        recyclerView.visibility = View.GONE
                        emptyState.visibility = View.VISIBLE
                        tvEmptyTitle.text = "Unable to load words"

                        Toast.makeText(
                            this@MainActivity,
                            "Failed to load words. Please try again.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    // * runs automatically whenever a word is added,updated or deleted
                    .collect { words ->
                        wordAdapter.updateWords(words)
                        updateEmptyState(words.isEmpty())
                    }
            }
        }
    }


    // ! Display the appropriate empty-state message
    private fun updateEmptyState(isEmpty: Boolean) {

        if (isEmpty) {

            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE

            tvEmptyTitle.text = when {
                searchQuery.isNotBlank() ->
                    "No matching words found"

                showingCompleted ->
                    "No completed words yet"

                else ->
                    "You have no words yet"
            }

        } else {

            recyclerView.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
        }
    }

    // ? Update selected tab appearance (HC)
    private fun updateTabAppearance() {
        // Define colors for active (selected) and inactive (unselected) tabs.
        val selectedColor = android.graphics.Color.parseColor("#1DA1F2")
        val unselectedColor = android.graphics.Color.parseColor("#757575")

        if (showingCompleted) {
            // Style "New Words" tab as unselected (gray text, normal weight, hidden indicator).
            tabNewWords.setTextColor(unselectedColor)
            tabNewWords.setTypeface(null, android.graphics.Typeface.NORMAL)
            indicatorNewWords.visibility = View.INVISIBLE

            // Style "Completed Words" tab as selected (blue text, bold weight, visible indicator).
            tabCompletedWords.setTextColor(selectedColor)
            tabCompletedWords.setTypeface(null, android.graphics.Typeface.BOLD)
            indicatorCompletedWords.visibility = View.VISIBLE
        } else {
            // Style "New Words" tab as selected (blue text, bold weight, visible indicator).
            tabNewWords.setTextColor(selectedColor)
            tabNewWords.setTypeface(null, android.graphics.Typeface.BOLD)
            indicatorNewWords.visibility = View.VISIBLE

            // Style "Completed Words" tab as unselected (gray text, normal weight, hidden indicator).
            tabCompletedWords.setTextColor(unselectedColor)
            tabCompletedWords.setTypeface(null, android.graphics.Typeface.NORMAL)
            indicatorCompletedWords.visibility = View.INVISIBLE
        }
    }


    // * Display sorting options (HC)
    private fun showSortDialog() {

        // Inflate the custom sort dialog layout and bind its views.
        val dialogView = layoutInflater.inflate(
            R.layout.dialog_sort,
            null
        )

        val rbSortTitle = dialogView.findViewById<RadioButton>(
            R.id.rbSortTitle
        )
        val rbSortDate = dialogView.findViewById<RadioButton>(
            R.id.rbSortDate
        )
        val rbAscending = dialogView.findViewById<RadioButton>(
            R.id.rbAscending
        )
        val rbDescending = dialogView.findViewById<RadioButton>(
            R.id.rbDescending
        )
        val btnSortDone = dialogView.findViewById<Button>(
            R.id.btnSortDone
        )

        // Restore current sorting selection (field and order).
        if (sortBy == "title") {
            rbSortTitle.isChecked = true
        } else {
            rbSortDate.isChecked = true
        }

        if (ascending) {
            rbAscending.isChecked = true
        } else {
            rbDescending.isChecked = true
        }

        // Build the AlertDialog and make the default window background transparent for rounded corners.
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // Save selected sort preferences, reload the word list, and close the dialog.
        btnSortDone.setOnClickListener {
            sortBy = if (rbSortTitle.isChecked) "title" else "date"
            ascending = rbAscending.isChecked
            loadWords()
            dialog.dismiss()
        }

        // Display the sorting dialog.
        dialog.show()
    }

}
