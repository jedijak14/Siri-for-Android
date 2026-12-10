package com.example.assistant

import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import com.example.AssistActivity

class SiriVoiceInteractionService : VoiceInteractionService()

class SiriVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return SiriVoiceInteractionSession(this)
    }
}

class SiriVoiceInteractionSession(
    private val serviceContext: android.content.Context
) : VoiceInteractionSession(serviceContext) {

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        val launchIntent = Intent(serviceContext, AssistActivity::class.java).apply {
            action = Intent.ACTION_ASSIST
            putExtra(EXTRA_FROM_POWER_ASSIST, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startAssistantActivity(launchIntent)
            } else {
                serviceContext.startActivity(launchIntent)
            }
        }.onFailure {
            serviceContext.startActivity(launchIntent)
        }
        hide()
    }

    companion object {
        const val EXTRA_FROM_POWER_ASSIST = "extra_from_power_assist"
    }
}
