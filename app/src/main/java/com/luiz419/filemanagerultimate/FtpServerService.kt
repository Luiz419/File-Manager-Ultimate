package com.luiz419.filemanagerultimate

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Environment
import android.widget.Toast
import org.apache.ftpserver.FtpServerFactory
import org.apache.ftpserver.listener.ListenerFactory
import org.apache.ftpserver.ftplet.Authority
import org.apache.ftpserver.usermanager.impl.BaseUser
import org.apache.ftpserver.usermanager.impl.WritePermission
import java.io.File

class FtpServerService : Service() {
    private var server: org.apache.ftpserver.FtpServer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getStringExtra("action") == "stop") {
            server?.stop()
            server = null
            stopSelf()
            Toast.makeText(this, "Servidor FTP parado", Toast.LENGTH_SHORT).show()
            return START_NOT_STICKY
        }
        if (server?.isStopped == false) {
            Toast.makeText(this, "Servidor FTP já está ativo", Toast.LENGTH_SHORT).show()
            return START_NOT_STICKY
        }
        try {
            val prefs = getSharedPreferences("ftp_settings", 0)
            val port = prefs.getInt("port", 2121)
            val username = prefs.getString("user", "fileuser") ?: "fileuser"
            val password = prefs.getString("password", "filepass123") ?: "filepass123"
            val rootPath = prefs.getString("root", Environment.getExternalStorageDirectory().absolutePath)
                ?: Environment.getExternalStorageDirectory().absolutePath
            val root = File(rootPath)
            require(port in 1..65535 && root.isDirectory && username.isNotBlank() && password.isNotBlank()) {
                "Configuração FTP inválida"
            }
            val factory = FtpServerFactory()
            val listener = ListenerFactory()
            listener.port = port
            factory.addListener("default", listener.createListener())
            val user = BaseUser()
            user.name = username
            user.password = password
            user.homeDirectory = root.canonicalPath
            user.setEnabled(true)
            user.maxIdleTime = 600
            user.authorities = listOf<Authority>(WritePermission())
            factory.userManager.save(user)
            server = factory.createServer()
            server?.start()
            Toast.makeText(this, "FTP ativo • porta $port • usuário $username", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Falha ao iniciar FTP: ${e.message}", Toast.LENGTH_LONG).show()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        server?.stop()
        server = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
