package com.example.word_learning

import android.content.Intent
import androidx.core.content.ContextCompat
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
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.word_learning.database.WordDao
import com.example.word_learning.database.WordDatabase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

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

    private var searchQuery = ""
    private var sortBy = "date"
    private var ascending = false
    private var showingCompleted = false

    private var wordsJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val database = WordDatabase.getDatabase(applicationContext)
        wordDao = database.wordDao()

        recyclerView = findViewById(R.id.recyclerViewWords)
        emptyState = findViewById(R.id.tvEmptyState)
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle)

        searchEt = findViewById(R.id.searchEt)
        btnSort = findViewById(R.id.btnSort)

        tabNewWords = findViewById(R.id.tabNewWords)
        tabCompletedWords = findViewById(R.id.tabCompletedWords)

        wordAdapter = WordAdapter { word ->
            val detailsIntent = Intent(
                this@MainActivity,
                WordDetailsActivity::class.java
            )

            detailsIntent.putExtra("WORD_ID", word.id)
            startActivity(detailsIntent)
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = wordAdapter

        findViewById<Button>(R.id.btnAddWord).setOnClickListener {
            startActivity(Intent(this, AddWordActivity::class.java))
        }

        // Search
        searchEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {
            }

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                searchQuery = s.toString().trim()
                loadWords()
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // Sort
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
        loadWords()

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }
    }


    private fun loadWords() {
        wordsJob?.cancel()

        wordsJob = lifecycleScope.launch {
            wordDao.getWords(
                isCompleted = showingCompleted,
                searchQuery = searchQuery,
                sortBy = sortBy,
                ascending = ascending
            ).collect { words ->

                // Update the existing adapter with database results
                wordAdapter.updateWords(words)


                // Update empty state
                if (words.isEmpty()) {
                    recyclerView.visibility = View.GONE
                    emptyState.visibility = View.VISIBLE

                    when {
                        searchQuery.isNotBlank() -> {
                            tvEmptyTitle.text = "No matching words found"

                        }

                        showingCompleted -> {
                            tvEmptyTitle.text = "No completed words yet"

                        }

                        else -> {
                            tvEmptyTitle.text = "You have no words yet"
                        }
                    }
                } else {
                    recyclerView.visibility = View.VISIBLE
                    emptyState.visibility = View.GONE
                }
            }
        }
    }


    private fun updateTabAppearance() {
        if (showingCompleted) {
            tabNewWords.setTextColor(
                getColor(android.R.color.darker_gray)
            )
            tabCompletedWords.setTextColor(
                ContextCompat.getColor(
                    this,
                    android.R.color.holo_blue_dark
                )
            )
        } else {
            tabNewWords.setTextColor(
                ContextCompat.getColor(
                    this,
                    android.R.color.holo_blue_dark
                )
            )
            tabCompletedWords.setTextColor(
                getColor(android.R.color.darker_gray)
            )
        }
    }


    private fun showSortDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_sort, null)
        val rbSortTitle = dialogView.findViewById<RadioButton>(R.id.rbSortTitle)
        val rbSortDate = dialogView.findViewById<RadioButton>(R.id.rbSortDate)
        val rbAscending = dialogView.findViewById<RadioButton>(R.id.rbAscending)
        val rbDescending = dialogView.findViewById<RadioButton>(R.id.rbDescending)

        // Pre-select current sort state so the dialog reflects what is active
        if (sortBy == "title") rbSortTitle.isChecked = true else rbSortDate.isChecked = true
        if (ascending) rbAscending.isChecked = true else rbDescending.isChecked = true

        AlertDialog.Builder(this)
            .setTitle("Sort Words")
            .setView(dialogView)
            .setPositiveButton("Apply") { _, _ ->
                sortBy = if (rbSortTitle.isChecked) "title" else "date"
                ascending = rbAscending.isChecked
                loadWords()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
