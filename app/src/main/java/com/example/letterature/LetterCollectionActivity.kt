package com.example.letterature

import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.letterature.data.local.LetterDao
import com.example.letterature.data.local.LetterDatabase
import com.example.letterature.data.local.LetterEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LetterCollectionActivity : AppCompatActivity() {

    private lateinit var letterDao: LetterDao

    private lateinit var inboxButton: Button
    private lateinit var sentButton: Button
    private lateinit var sectionTitle: TextView
    private lateinit var lettersContainer: LinearLayout

    private var lettersJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_letter_collection)

        val root = findViewById<LinearLayout>(R.id.main)
        val originalLeft = root.paddingLeft
        val originalTop = root.paddingTop
        val originalRight = root.paddingRight
        val originalBottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                originalLeft + systemBars.left,
                originalTop + systemBars.top,
                originalRight + systemBars.right,
                originalBottom + systemBars.bottom
            )

            insets
        }

        // Connect to the existing Room database.
        letterDao = LetterDatabase.getDatabase(this).letterDao()

        // Connect XML elements to Kotlin.
        inboxButton = findViewById(R.id.inboxButton)
        sentButton = findViewById(R.id.sentButton)
        sectionTitle = findViewById(R.id.sectionTitle)
        lettersContainer = findViewById(R.id.lettersContainer)

        // Display received letters.
        inboxButton.setOnClickListener {
            loadLetters(isReceived = true)
        }

        // Display sent letters.
        sentButton.setOnClickListener {
            loadLetters(isReceived = false)
        }

        // Open the Inbox by default.
        loadLetters(isReceived = true)
    }

    // Retrieve letters from Room.
    private fun loadLetters(isReceived: Boolean) {

        lettersJob?.cancel()

        sectionTitle.text = if (isReceived) {
            "Inbox"
        } else {
            "Sent Letters"
        }

        inboxButton.isEnabled = !isReceived
        sentButton.isEnabled = isReceived

        lettersJob = lifecycleScope.launch {

            val lettersFlow = if (isReceived) {
                letterDao.getReceivedLetters()
            } else {
                letterDao.getSentLetters()
            }

            lettersFlow.collect { letters ->
                displayLetters(letters, isReceived)
            }
        }
    }

    // Display the retrieved letters.
    private fun displayLetters(
        letters: List<LetterEntity>,
        isReceived: Boolean
    ) {

        lettersContainer.removeAllViews()

        if (letters.isEmpty()) {

            val emptyText = TextView(this).apply {

                text = if (isReceived) {
                    "Your inbox is empty.\nReceived letters will appear here."
                } else {
                    "No sent letters yet.\nLetters you send will appear here."
                }

                textSize = 16f
                setTextColor(Color.parseColor("#777777"))
                gravity = android.view.Gravity.CENTER

                setPadding(
                    dp(16),
                    dp(32),
                    dp(16),
                    dp(32)
                )
            }

            lettersContainer.addView(emptyText)

            return
        }

        letters.forEach { letter ->

            val letterCard = LinearLayout(this).apply {

                orientation = LinearLayout.VERTICAL

                setPadding(
                    dp(16),
                    dp(16),
                    dp(16),
                    dp(16)
                )

                setBackgroundColor(
                    Color.parseColor("#F5F1FA")
                )

                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(12)
                }

                isClickable = true
                isFocusable = true
            }

            val nameText = TextView(this).apply {

                text = if (isReceived) {
                    "💌 From: ${letter.senderName}"
                } else {
                    "💌 To: ${letter.recipientName}"
                }

                textSize = 18f

                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

                setTextColor(
                    Color.parseColor("#333333")
                )
            }

            val messagePreview = TextView(this).apply {

                text = letter.message

                textSize = 15f
                maxLines = 2

                ellipsize =
                    android.text.TextUtils.TruncateAt.END

                setTextColor(
                    Color.parseColor("#555555")
                )

                setPadding(0, dp(8), 0, dp(8))
            }

            val dateText = TextView(this).apply {

                text = formatDate(letter.createdAt)

                textSize = 12f

                setTextColor(
                    Color.parseColor("#777777")
                )
            }

            letterCard.addView(nameText)
            letterCard.addView(messagePreview)
            letterCard.addView(dateText)

            // Open the complete letter when tapped.
            letterCard.setOnClickListener {
                showLetter(letter)
            }

            lettersContainer.addView(letterCard)
        }
    }

    // Display the complete letter.
    private fun showLetter(letter: LetterEntity) {

        val letterDetails = """
            From: ${letter.senderName}
            To: ${letter.recipientName}
            Date: ${formatDate(letter.createdAt)}

            ${letter.message}

            Stationery: ${letter.stationeryId}
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("💌 Letter")
            .setMessage(letterDetails)
            .setPositiveButton("Close", null)
            .show()
    }

    // Convert the saved timestamp into a readable date.
    private fun formatDate(timestamp: Long): String {

        val formatter = SimpleDateFormat(
            "MMM dd, yyyy • hh:mm a",
            Locale.getDefault()
        )

        return formatter.format(Date(timestamp))
    }

    // Convert density-independent pixels.
    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
    }
}
