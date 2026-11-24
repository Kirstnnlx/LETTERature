package com.example.letterature

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.letterature.model.Letter
import com.example.letterature.model.LetterProtocol
import java.util.UUID

class LetterComposerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LETTER = "extra_letter"
        const val EXTRA_IS_CONNECTED = "extra_is_connected"
    }

    private lateinit var senderNameInput: EditText
    private lateinit var recipientNameInput: EditText
    private lateinit var letterMessageInput: EditText

    private lateinit var stationeryRadioGroup: RadioGroup

    private lateinit var previewLetterButton: Button
    private lateinit var sendLetterButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_letter_composer)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.ime()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        initializeViews()
        setupListeners()
    }

    // Connect Kotlin variables to XML elements.
    private fun initializeViews() {

        senderNameInput =
            findViewById(R.id.senderNameInput)

        recipientNameInput =
            findViewById(R.id.recipientNameInput)

        letterMessageInput =
            findViewById(R.id.letterMessageInput)

        stationeryRadioGroup =
            findViewById(R.id.stationeryRadioGroup)

        previewLetterButton =
            findViewById(R.id.previewLetterButton)

        sendLetterButton =
            findViewById(R.id.sendLetterButton)

        // Enable sending if a Bluetooth connection exists.
        val isConnected = intent.getBooleanExtra(
            EXTRA_IS_CONNECTED,
            false
        )

        sendLetterButton.isEnabled = isConnected
    }

    // Handle button actions.
    private fun setupListeners() {

        previewLetterButton.setOnClickListener {

            val letter = createLetter()

            if (letter != null) {
                showLetterPreview(letter)
            }
        }

        sendLetterButton.setOnClickListener {

            val letter = createLetter()

            if (letter != null) {
                confirmSendLetter(letter)
            }
        }
    }

    // Validate the user's letter details.
    private fun validateInputs(): Boolean {

        val senderName =
            senderNameInput.text.toString().trim()

        val recipientName =
            recipientNameInput.text.toString().trim()

        val message =
            letterMessageInput.text.toString().trim()

        senderNameInput.error = null
        recipientNameInput.error = null
        letterMessageInput.error = null

        if (senderName.isEmpty()) {

            senderNameInput.error =
                "Please enter your name."

            senderNameInput.requestFocus()

            return false
        }

        if (recipientName.isEmpty()) {

            recipientNameInput.error =
                "Please enter the recipient's name."

            recipientNameInput.requestFocus()

            return false
        }

        if (message.isEmpty()) {

            letterMessageInput.error =
                "Please write your letter."

            letterMessageInput.requestFocus()

            return false
        }

        return true
    }

    // Retrieve the selected stationery ID.
    private fun getSelectedStationeryId(): String {

        return when (
            stationeryRadioGroup.checkedRadioButtonId
        ) {

            R.id.floralStationery -> "floral-01"

            R.id.blueStationery -> "blue-01"

            else -> "classic-01"
        }
    }

    // Convert stationery IDs into readable names.
    private fun getStationeryName(
        stationeryId: String
    ): String {

        return when (stationeryId) {

            "floral-01" -> "Vintage Floral"

            "blue-01" -> "Dusty Blue"

            else -> "Classic Paper"
        }
    }

    // Create a personalized Letter object.
    private fun createLetter(): Letter? {

        if (!validateInputs()) {
            return null
        }

        return Letter(

            id = UUID.randomUUID().toString(),

            senderName =
                senderNameInput.text.toString().trim(),

            recipientName =
                recipientNameInput.text.toString().trim(),

            message =
                letterMessageInput.text.toString(),

            stationeryId =
                getSelectedStationeryId(),

            createdAt =
                System.currentTimeMillis()
        )
    }

    // Display the personalized letter preview.
    private fun showLetterPreview(letter: Letter) {

        val stationeryName =
            getStationeryName(letter.stationeryId)

        val previewContent =
            "To: ${letter.recipientName}\n\n" +
                    "${letter.message}\n\n" +
                    "From: ${letter.senderName}\n\n" +
                    "Stationery: $stationeryName"

        AlertDialog.Builder(this)
            .setTitle("Letter Preview")
            .setMessage(previewContent)
            .setPositiveButton("Continue Editing", null)
            .show()
    }

    // Ask for confirmation before sending.
    private fun confirmSendLetter(letter: Letter) {

        AlertDialog.Builder(this)
            .setTitle("Send Letter")
            .setMessage(
                "Are you ready to send your letter " +
                        "to ${letter.recipientName}?"
            )
            .setNegativeButton("Continue Editing", null)
            .setPositiveButton("Send") { _, _ ->

                returnLetterToMainActivity(letter)
            }
            .show()
    }

    // Return the encoded letter to MainActivity.
    private fun returnLetterToMainActivity(letter: Letter) {

        val encodedLetter =
            LetterProtocol.encode(letter)

        val resultIntent = Intent().apply {

            putExtra(
                EXTRA_LETTER,
                encodedLetter
            )
        }

        setResult(
            RESULT_OK,
            resultIntent
        )

        finish()
    }
}
