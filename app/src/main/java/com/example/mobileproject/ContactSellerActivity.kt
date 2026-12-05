
package com.example.mobileproject

import android.graphics.Color
import android.view.View
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import androidx.appcompat.app.AppCompatActivity

class ContactSellerActivity : AppCompatActivity() {

    private lateinit var messagesContainer: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var messageInput: EditText

    private lateinit var sendButton: Button
    private var conversation: DocumentReference? = null
    private var messageListener: ListenerRegistration? = null
    private var conversationExists = false

    // Set up the conversation screen with the listing and seller information.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contact_seller)

        val sellerName =
            intent.getStringExtra("seller") ?: "Seller"

        val productName =
            intent.getStringExtra("name") ?: "Product"

        val productPrice =
            intent.getDoubleExtra("price", 0.0)

        val imageResId =
            intent.getIntExtra(
                "imageResId",
                R.drawable.ic_launcher_foreground
            )

        findViewById<TextView>(R.id.chatProductName).text =
            productName

        findViewById<TextView>(R.id.chatProductPrice).text =
            "$%.2f CAD".format(productPrice)

        findViewById<ImageView>(R.id.chatProductImage)
            .showListingPhoto(intent.getStringExtra("image"), imageResId)

        messagesContainer =
            findViewById(R.id.chatMessagesContainer)

        scrollView =
            findViewById(R.id.chatScrollView)

        messageInput =
            findViewById(R.id.chatMessageInput)

        findViewById<TextView>(R.id.chatBackButton)
            .setOnClickListener {
                finish()
            }

        sendButton = findViewById(R.id.chatSendButton)
        val buyerUid = FirebaseAuth.getInstance().currentUser?.uid
        val sellerUid = intent.getStringExtra("sellerUid")
        val listingId = intent.getStringExtra("listingId")
        val existingId = intent.getStringExtra("conversationId")
        if (sellerUid != null || existingId != null) {
            findViewById<TextView>(R.id.chatSellerName).apply {
                text = sellerName
                visibility = View.VISIBLE
            }
            if (buyerUid == null || (existingId == null && (buyerUid == sellerUid || listingId == null))) {
                sendButton.isEnabled = false
                messageInput.isEnabled = false
                messageInput.hint = if (buyerUid == null) "Sign in to send messages" else "This is your listing"
                return
            }
            val reference = FirebaseFirestore.getInstance().collection("conversations")
                .document(existingId ?: "${listingId}_$buyerUid")
            conversation = reference
            conversationExists = existingId != null
            messageInput.filters = arrayOf(android.text.InputFilter.LengthFilter(2000))
            sendButton.setOnClickListener {
                val body = messageInput.text.toString().trim()
                if (body.isEmpty()) {
                    messageInput.error = "Please write a message"
                } else {
                    sendMessage(reference, buyerUid, listingId, sellerUid, body)
                }
            }
            return
        }

        findViewById<View>(R.id.chatComposer).visibility = View.GONE
        findViewById<View>(R.id.chatUnavailableNotice).visibility = View.VISIBLE
    }

    // Resume observing messages once an existing conversation is available.
    override fun onStart() {
        super.onStart()
        val reference = conversation ?: return
        if (conversationExists) {
            observeMessages(reference)
        } else {
            reference.get(Source.SERVER).addOnSuccessListener(this) { document ->
                if (document.exists()) {
                    conversationExists = true
                    observeMessages(reference)
                }
            }
        }
    }

    // Detach the Firestore listener when the conversation screen leaves the foreground.
    override fun onStop() {
        messageListener?.remove()
        messageListener = null
        super.onStop()
    }

    // Listen for the latest messages and render them in timestamp order.
    private fun observeMessages(reference: DocumentReference) {
        if (messageListener != null) return
        messageListener = reference.collection("messages").orderBy("createdAt").limitToLast(100)
            .addSnapshotListener(this) { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Could not load messages.", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                messagesContainer.removeAllViews()
                snapshot?.documents?.forEach { document ->
                    val text = document.getString("text") ?: return@forEach
                    addMessage(text, document.getString("senderUid") == uid)
                }
            }
    }

    // Find or create the conversation before sending the first message.
    private fun sendMessage(
        reference: DocumentReference,
        senderUid: String,
        listingId: String?,
        sellerUid: String?,
        body: String
    ) {
        sendButton.isEnabled = false
        // Write the message with its sender UID and a Firestore timestamp.
        fun sendToConversation() {
            conversationExists = true
            observeMessages(reference)
            reference.collection("messages").add(
                mapOf("senderUid" to senderUid, "text" to body, "createdAt" to FieldValue.serverTimestamp())
            ).addOnCompleteListener(this) { task ->
                sendButton.isEnabled = true
                if (task.isSuccessful) {
                    if (messageInput.text.toString().trim() == body) messageInput.text.clear()
                } else {
                    showSendFailure()
                }
            }
        }

        if (conversationExists) {
            sendToConversation()
            return
        }
        reference.set(
            mapOf(
                "listingId" to listingId,
                "buyerUid" to senderUid,
                "sellerUid" to sellerUid,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).addOnCompleteListener(this) { created ->
            if (created.isSuccessful) {
                sendToConversation()
            } else {
                // Another session may already have created this conversation.
                reference.get(Source.SERVER).addOnCompleteListener(this) { existing ->
                    if (existing.isSuccessful && existing.result.exists()) {
                        sendToConversation()
                    } else {
                        showSendFailure()
                    }
                }
            }
        }
    }

    // Re-enable Send and let the user know they can retry.
    private fun showSendFailure() {
        sendButton.isEnabled = true
        Toast.makeText(this, "Could not send your message. Try again.", Toast.LENGTH_SHORT).show()
    }

    // Convert density-independent spacing to pixels for message bubbles.
    private fun dp(value: Int): Int {
        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    // Add a message bubble styled and aligned according to who sent it.
    private fun addMessage(
        message: String,
        isMine: Boolean
    ) {
        val messageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL

            gravity = if (isMine) {
                Gravity.END
            } else {
                Gravity.START
            }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }
        }

        val bubbleColor = if (isMine) {
            Color.parseColor("#B89B5E")
        } else {
            Color.parseColor("#EEE6D6")
        }

        val bubbleBackground =
            GradientDrawable().apply {
                setColor(bubbleColor)
                cornerRadius = dp(16).toFloat()
            }

        val messageBubble = TextView(this).apply {
            text = message
            textSize = 15f
            setTextColor(Color.parseColor("#29251F"))
            setPadding(
                dp(14),
                dp(12),
                dp(14),
                dp(12)
            )

            background = bubbleBackground

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                width = dp(270)
            }
        }

        messageRow.addView(messageBubble)
        messagesContainer.addView(messageRow)

        scrollView.post {
            scrollView.fullScroll(ScrollView.FOCUS_DOWN)
        }
    }
}
