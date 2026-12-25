package com.luiz419.filemanagerultimate

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Environment
import android.widget.Toast
import org.apache.ftpserver.FtpServerFactory
import org.apache.ftpserver.listener.ListenerFactory
import org.apache.ftpserver.ftplet.User
import org.apache.ftpserver.ftplet.Authority
import org.apache.ftpserver.ftplet.FtpException
import org.apache.ftpserver.usermanager.impl.BaseUser
import org.apache.ftpserver.usermanager.impl.WritePermission
import org.apache.ftpserver.usermanager.impl.ConcurrentLoginPermission
import org.apache.ftpserver.usermanager.impl.TransferRatePermission
import org.apache.ftpserver.usermanager.impl.AnonymousAuthenticator
import java.io.File

class FtpServerService : Service() {
    private var server: org.apache.ftpserver.FtpServer? = null

    override fun onCreate() {
        super.onCreate()
        try {
            val factory = FtpServerFactory()
            val listener = ListenerFactory()
            listener.port = 2121
            factory.addListener("default", listener.createListener())
            val anonymous = BaseUser()
            anonymous.name = "anonymous"
            anonymous.homeDirectory = Environment.getExternalStorageDirectory().absolutePath
            anonymous.isEnabled = true
            anonymous.maxIdleTime = 600
            anonymous.authorities = listOf<Authority>(WritePermission())
            factory.userManager.save(anonymous)
            factory.authenticator = AnonymousAuthenticator()
            server = factory.createServer()
            server?.start()
            Toast.makeText(this, "FTP iniciado na porta 2121 (usuário anonymous)", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Falha ao iniciar FTP: ${e.message}", Toast.LENGTH_LONG).show()
            stopSelf()
        }
    }

    override fun onDestroy() {
        server?.stop()
        server = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}