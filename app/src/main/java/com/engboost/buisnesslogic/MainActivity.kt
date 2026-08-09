package com.engboost.buisnesslogic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.impl.BusinessLogicFactory
import com.engboost.buisnesslogic.ui.theme.BuisnessLogicTheme
import kotlinx.coroutines.flow.collect

class MainActivity : ComponentActivity() {
    private val businessLogic: BusinessLogic by lazy {
        BusinessLogicFactory.create(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BuisnessLogicTheme {
                DemoChatScreen(businessLogic)
            }
        }
    }
}

@Composable
private fun DemoChatScreen(
    businessLogic: BusinessLogic,
) {
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var answerText by remember { mutableStateOf("") }
    var canSendAnswer by remember { mutableStateOf(false) }

    LaunchedEffect(businessLogic) {
        businessLogic.messagesToUser.collect { message ->
            messages += ChatMessage(text = message, isFromUser = false)
            canSendAnswer = true
        }
    }
    LaunchedEffect(businessLogic) {
        businessLogic.start()
        businessLogic.loadConfig("configs/active-config.json")
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
        ) {
            Text(
                text = "Проверка бизнес-логики",
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Вопрос и время ожидания ответа загружаются из JSON-конфига.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                messages.forEach { message ->
                    Text(
                        text = if (message.isFromUser) "Вы: ${message.text}" else "Модуль: ${message.text}",
                        fontWeight = if (message.isFromUser) FontWeight.Normal else FontWeight.SemiBold,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    modifier = Modifier.weight(1f),
                    enabled = canSendAnswer,
                    label = { Text("Ваш ответ") },
                    singleLine = true,
                )
                Spacer(modifier = Modifier.padding(4.dp))
                Button(
                    onClick = {
                        val text = answerText.trim()
                        if (text.isNotEmpty()) {
                            messages += ChatMessage(text = text, isFromUser = true)
                            businessLogic.sendByClient(text)
                            answerText = ""
                            canSendAnswer = false
                        }
                    },
                    enabled = canSendAnswer && answerText.isNotBlank(),
                ) {
                    Text("Отправить")
                }
            }
        }
    }
}

private data class ChatMessage(
    val text: String,
    val isFromUser: Boolean,
)
