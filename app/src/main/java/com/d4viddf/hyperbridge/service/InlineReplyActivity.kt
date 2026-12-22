package com.d4viddf.hyperbridge.service

// Android+ modification: user-initiated reply in a normal Activity, no overlay permission.
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.ui.theme.HyperBridgeTheme

class InlineReplyActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val target = intent.getParcelableExtra("pending_intent", PendingIntent::class.java)
        val key = intent.getStringExtra("result_key")
        if (target == null || key.isNullOrBlank() || target.creatorPackage != intent.getStringExtra("package_name")) { finish(); return }
        setContent {
            HyperBridgeTheme {
                Surface(Modifier.fillMaxSize()) {
                    var message by remember { mutableStateOf("") }
                    Column(Modifier.padding(24.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Android+ HyperIsland", style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.flow_reply))
                        OutlinedTextField(value = message, onValueChange = { message = it }, modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.flow_message)) })
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { finish() }) { Text(stringResource(R.string.cancel)) }
                            Button(enabled = message.isNotBlank(), onClick = {
                                try {
                                    val result = Intent()
                                    RemoteInput.addResultsToIntent(arrayOf(RemoteInput.Builder(key).build()), result, Bundle().apply { putCharSequence(key, message) })
                                    target.send(this@InlineReplyActivity, 0, result)
                                    finish()
                                } catch (_: PendingIntent.CanceledException) {
                                    Toast.makeText(this@InlineReplyActivity, getString(R.string.flow_reply_expired), Toast.LENGTH_SHORT).show()
                                }
                            }) { Text(stringResource(R.string.flow_send)) }
                        }
                    }
                }
            }
        }
    }
}
